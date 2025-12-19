package io.github.xesam.onion;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 统一洋葱模型模板
 * 支持同步和异步执行，保持拦截器的原始添加顺序
 * 使用Java 8+的CompletableFuture实现异步
 *
 * @param <T> 请求类型
 * @param <R> 响应类型
 */
public class TinyOnionAsync8<T, R> extends AsyncOnionBase<T, CompletableFuture<R>> {
    protected final List<InterceptorBase<T, R>> interceptors;
    protected final AsyncProcessor<T, R> processor;
    protected final ExceptionHandler<T, R> exceptionHandler;

    private TinyOnionAsync8(Builder<T, R> builder) {
        this.interceptors = new ArrayList<>(builder.interceptors);
        this.processor = builder.processor;
        this.exceptionHandler = builder.exceptionHandler != null ? builder.exceptionHandler : new DefaultExceptionHandler<>();
    }

    /**
     * 异步执行请求
     *
     * @param request 请求对象
     * @return CompletableFuture<响应对象>
     */
    @Override
    public CompletableFuture<R> execute(T request) {
        try {
            Context<T> context = new Context<>(request);
            RealInterceptorChain<T, R> chain = new RealInterceptorChain<>(interceptors, 0, request, context, processor);
            return chain.proceed(request).exceptionally(e -> {
                // e是Throwable类型，需要转换为Exception
                Exception exceptionToHandle = null;
                if (e instanceof Exception) {
                    exceptionToHandle = (Exception) e;
                    // 如果是CompletionException，获取其cause作为实际异常
                    if (e instanceof java.util.concurrent.CompletionException && e.getCause() instanceof Exception) {
                        exceptionToHandle = (Exception) e.getCause();
                    }
                } else {
                    // 如果是Error或其他Throwable，包装为RuntimeException
                    exceptionToHandle = new RuntimeException(e);
                }
                Exception unwrappedException = unwrapRuntimeException(exceptionToHandle);
                return exceptionHandler.handleException(request, context, unwrappedException);
            });
        } catch (Exception e) {
            Exception unwrappedException = unwrapRuntimeException(e);
            try {
                return CompletableFuture.completedFuture(exceptionHandler.handleException(request, new Context<>(request), unwrappedException));
            } catch (Exception handlerException) {
                CompletableFuture<R> future = new CompletableFuture<>();
                future.completeExceptionally(new RuntimeException("Exception handler failed to handle exception", handlerException));
                return future;
            }
        }
    }

    /**
     * 构建器
     */
    public static class Builder<T, R> {
        protected final List<InterceptorBase<T, R>> interceptors = new ArrayList<>();
        protected AsyncProcessor<T, R> processor;
        protected ExceptionHandler<T, R> exceptionHandler;

        /**
         * 添加同步拦截器
         *
         * @param syncInterceptor 同步拦截器
         * @return 构建器
         */
        public Builder<T, R> addSyncInterceptor(SyncInterceptor<T, R> syncInterceptor) {
            return addInterceptor(syncInterceptor);
        }

        /**
         * 添加异步拦截器
         *
         * @param asyncInterceptor 异步拦截器
         * @return 构建器
         */
        public Builder<T, R> addAsyncInterceptor(AsyncInterceptor<T, R> asyncInterceptor) {
            return addInterceptor(asyncInterceptor);
        }

        /**
         * 添加拦截器，自动根据类型判断是同步还是异步
         *
         * @param interceptor 拦截器，可以是SyncInterceptor或AsyncInterceptor
         * @return 构建器
         */
        public Builder<T, R> addInterceptor(InterceptorBase<T, R> interceptor) {
            AsyncOnionBase.InterceptorWrapper.Type type;
            if (interceptor instanceof SyncInterceptor) {
                type = InterceptorBase.Type.SYNC;
            } else if (interceptor instanceof AsyncInterceptor) {
                type = InterceptorBase.Type.ASYNC;
            } else {
                throw new IllegalArgumentException("Unknown interceptor type: " + interceptor.getClass().getName());
            }
            interceptors.add(new AsyncOnionBase.InterceptorWrapper<>(type, interceptor));
            return this;
        }

        /**
         * 设置核心业务处理器（只支持AsyncProcessor）
         *
         * @param processor 核心业务处理器
         * @return 构建器
         */
        public Builder<T, R> processor(AsyncProcessor<T, R> processor) {
            this.processor = processor;
            return this;
        }

        /**
         * 设置异常处理器
         *
         * @param exceptionHandler 异常处理器
         * @return 构建器
         */
        public Builder<T, R> exceptionHandler(ExceptionHandler<T, R> exceptionHandler) {
            this.exceptionHandler = exceptionHandler;
            return this;
        }

        /**
         * 构建洋葱模型实例
         *
         * @return 洋葱模型实例
         */
        public TinyOnionAsync8<T, R> build() {
            if (processor == null) {
                throw new IllegalArgumentException("Processor must not be null");
            }
            return new TinyOnionAsync8<>(this);
        }
    }

    /**
     * 实际的责任链实现（优化版本）
     * 复用当前实例，避免每次调用proceed都创建新对象
     */
    static class RealInterceptorChain<T, R> implements Chain<T, R> {
        private final List<InterceptorBase<T, R>> interceptors;
        private final AsyncProcessor<T, R> processor;
        private int index;
        private T request;
        private Context<T> context;

        RealInterceptorChain(List<InterceptorBase<T, R>> interceptors, int index, T request, Context<T> context, AsyncProcessor<T, R> processor) {
            this.interceptors = interceptors;
            this.processor = processor;
            this.index = index;
            this.request = request;
            this.context = context;
        }

        @Override
        public T request() {
            return request;
        }

        @Override
        public Context<T> context() {
            return context;
        }

        @Override
        public CompletableFuture<R> proceed(T request) {
            // 保存当前状态，用于支持拦截器多次调用proceed的情况
            int oldIndex = this.index;
            T oldRequest = this.request;
            Context<T> oldContext = this.context;
            
            try {
                // 更新状态
                this.index++;
                this.request = request;
                this.context = new Context<>(request);
                
                if (this.index > interceptors.size()) {
                    // 直接执行AsyncProcessor
                    return processor.process(request);
                }

                @SuppressWarnings("unchecked")
                AsyncOnionBase.InterceptorWrapper<T, R> wrapper = (AsyncOnionBase.InterceptorWrapper<T, R>) interceptors.get(this.index - 1);
                if (wrapper.getType() == InterceptorBase.Type.SYNC) {
                    try {
                        SyncInterceptor<T, R> syncInterceptor = (SyncInterceptor<T, R>) wrapper.getInterceptor();
                        return CompletableFuture.completedFuture(syncInterceptor.intercept(this));
                    } catch (Exception e) {
                        CompletableFuture<R> future = new CompletableFuture<>();
                        future.completeExceptionally(e);
                        return future;
                    }
                } else if (wrapper.getType() == InterceptorBase.Type.ASYNC) {
                    AsyncInterceptor<T, R> asyncInterceptor = (AsyncInterceptor<T, R>) wrapper.getInterceptor();
                    return asyncInterceptor.intercept(this);
                } else {
                    throw new IllegalArgumentException("Unknown interceptor type: " + wrapper.getType());
                }
            } finally {
                // 恢复状态，确保拦截器多次调用proceed时的正确性
                this.index = oldIndex;
                this.request = oldRequest;
                this.context = oldContext;
            }
        }
    }

    /**
     * 异步拦截器接口
     * 异步拦截处理，返回响应的CompletableFuture
     *
     * @param <T> 请求类型
     * @param <R> 响应类型
     * @author xesam
     */
    public interface AsyncInterceptor<T, R> extends InterceptorBase<T, R> {
        /**
         * 异步拦截处理方法
         *
         * @param chain 责任链
         * @return CompletableFuture<响应对象>
         */
        CompletableFuture<R> intercept(Chain<T, R> chain);
    }

    /**
     * 异步处理器接口
     * 异步处理请求，返回响应的CompletableFuture
     *
     * @param <T> 请求类型
     * @param <R> 响应类型
     * @author xesam
     */
    public interface AsyncProcessor<T, R> {
        /**
         * 异步处理请求
         *
         * @param request 请求对象
         * @return CompletableFuture<响应对象>
         */
        CompletableFuture<R> process(T request);
    }

    /**
     * 责任链接口
     * 支持同步和异步proceed方法
     * 用于在拦截器之间传递请求和上下文
     *
     * @param <T> 请求类型
     * @param <R> 响应类型
     * @author xesam
     */
    public interface Chain<T, R> extends ChainBase<T, CompletableFuture<R>> {
    }

    /**
     * 同步拦截器接口
     * 同步拦截处理，返回响应对象
     *
     * @param <T> 请求类型
     * @param <R> 响应类型
     * @author xesam
     */
    public interface SyncInterceptor<T, R> extends InterceptorBase<T, R> {
        /**
         * 同步拦截处理方法
         *
         * @param chain 责任链
         * @return 响应对象
         * @throws Exception 执行过程中的异常
         */
        R intercept(Chain<T, R> chain) throws Exception;
    }
}