package io.github.xesam.onion;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;

/**
 * 统一洋葱模型模板（Java 7兼容版）
 * 支持同步和异步执行，保持拦截器的原始添加顺序
 * 使用Java 7的Future实现异步
 *
 * @param <T> 请求类型
 * @param <R> 响应类型
 */
public class TinyOnionAsync7<T, R> extends AsyncOnionBase<T, Future<R>> {
    protected final List<InterceptorBase<T, R>> interceptors;
    protected final AsyncProcessor<T, R> processor;
    protected final ExceptionHandler<T, R> exceptionHandler;

    private TinyOnionAsync7(Builder<T, R> builder) {
        this.interceptors = new ArrayList<>(builder.interceptors);
        this.processor = builder.processor;
        this.exceptionHandler = builder.exceptionHandler != null ? builder.exceptionHandler : new DefaultExceptionHandler<>();
    }

    /**
     * 异步执行请求
     *
     * @param request 请求对象
     * @return Future<响应对象>
     */
    @Override
    public Future<R> execute(T request) {
        try {
            Context<T> context = new Context<>(request);
            RealInterceptorChain<T, R> chain = new RealInterceptorChain<>(interceptors, 0, request, context, processor, exceptionHandler);
            return chain.proceed(request);
        } catch (Exception e) {
            // 处理执行过程中的异常
            try {
                R response = exceptionHandler.handleException(request, new Context<>(request), e);
                // 返回已完成的Future
                return new CompletedFuture<>(response);
            } catch (Exception handlerException) {
                // 异常处理器本身也抛出异常，返回异常的Future
                return new FailedFuture<>(new RuntimeException("Exception handler failed to handle exception", handlerException));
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
            interceptors.add(new InterceptorWrapper<>(type, interceptor));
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
        public TinyOnionAsync7<T, R> build() {
            if (processor == null) {
                throw new IllegalArgumentException("Processor must not be null");
            }
            return new TinyOnionAsync7<>(this);
        }
    }

    /**
     * 实际的责任链实现（优化版本）
     * 复用当前实例，避免每次调用proceed都创建新对象
     */
    static class RealInterceptorChain<T, R> implements Chain<T, R> {
        private final java.util.List<InterceptorBase<T, R>> interceptors;
        private final AsyncProcessor<T, R> processor;
        private final ExceptionHandler<T, R> exceptionHandler;
        private int index;
        private T request;
        private Context<T> context;

        RealInterceptorChain(java.util.List<InterceptorBase<T, R>> interceptors, int index, T request, Context<T> context, AsyncProcessor<T, R> processor, ExceptionHandler<T, R> exceptionHandler) {
            this.interceptors = interceptors;
            this.processor = processor;
            this.exceptionHandler = exceptionHandler;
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
        public Future<R> proceed(T request) {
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
                    // 执行处理器，只支持AsyncProcessor
                    return processor.process(request);
                }

                // 获取当前拦截器包装类
                @SuppressWarnings("unchecked")
                InterceptorWrapper<T, R> wrapper = (InterceptorWrapper<T, R>) interceptors.get(this.index - 1);

                // 根据包装类的类型字段判断，避免instanceof检查
                if (wrapper.getType() == InterceptorBase.Type.SYNC) {
                    try {
                        // 直接转换为SyncInterceptor，无需再检查类型
                        SyncInterceptor<T, R> syncInterceptor = (SyncInterceptor<T, R>) wrapper.getInterceptor();
                        return new SyncInterceptorFuture<>(syncInterceptor, this);
                    } catch (final Exception e) {
                        return new FailedFuture<>(e);
                    }
                } else if (wrapper.getType() == InterceptorBase.Type.ASYNC) {
                    // 直接转换为AsyncInterceptor，无需再检查类型
                    AsyncInterceptor<T, R> asyncInterceptor = (AsyncInterceptor<T, R>) wrapper.getInterceptor();
                    return asyncInterceptor.intercept(this);
                } else {
                    return new FailedFuture<>(new IllegalArgumentException("Unknown interceptor type: " + wrapper.getType()));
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
     * 同步拦截器的Future包装类
     */
    static class SyncInterceptorFuture<T, R> implements Future<R> {
        private final FutureTask<R> futureTask;

        SyncInterceptorFuture(final SyncInterceptor<T, R> interceptor, final Chain<T, R> chain) {
            this.futureTask = new FutureTask<>(new Callable<R>() {
                @Override
                public R call() throws Exception {
                    return interceptor.intercept(chain);
                }
            });
            // 立即执行，因为同步拦截器应该在当前线程执行
            this.futureTask.run();
        }

        @Override
        public boolean cancel(boolean mayInterruptIfRunning) {
            return futureTask.cancel(mayInterruptIfRunning);
        }

        @Override
        public boolean isCancelled() {
            return futureTask.isCancelled();
        }

        @Override
        public boolean isDone() {
            return futureTask.isDone();
        }

        @Override
        public R get() throws InterruptedException, ExecutionException {
            return futureTask.get();
        }

        @Override
        public R get(long timeout, java.util.concurrent.TimeUnit unit) throws InterruptedException, ExecutionException, java.util.concurrent.TimeoutException {
            return futureTask.get(timeout, unit);
        }
    }

    /**
     * 已完成的Future实现
     */
    static class CompletedFuture<T> implements Future<T> {
        private final T result;

        CompletedFuture(T result) {
            this.result = result;
        }

        @Override
        public boolean cancel(boolean mayInterruptIfRunning) {
            return false;
        }

        @Override
        public boolean isCancelled() {
            return false;
        }

        @Override
        public boolean isDone() {
            return true;
        }

        @Override
        public T get() {
            return result;
        }

        @Override
        public T get(long timeout, java.util.concurrent.TimeUnit unit) {
            return result;
        }
    }

    /**
     * 失败的Future实现
     */
    static class FailedFuture<T> implements Future<T> {
        private final Exception exception;

        FailedFuture(Exception exception) {
            this.exception = exception;
        }

        @Override
        public boolean cancel(boolean mayInterruptIfRunning) {
            return false;
        }

        @Override
        public boolean isCancelled() {
            return false;
        }

        @Override
        public boolean isDone() {
            return true;
        }

        @Override
        public T get() throws ExecutionException {
            throw new ExecutionException(exception);
        }

        @Override
        public T get(long timeout, java.util.concurrent.TimeUnit unit) throws ExecutionException {
            throw new ExecutionException(exception);
        }
    }

    /**
     * 异步拦截器接口
     * 异步拦截处理，返回响应的Future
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
         * @return Future<响应对象>
         */
        Future<R> intercept(Chain<T, R> chain);
    }

    /**
     * 异步处理器接口
     * 异步处理请求，返回响应的Future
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
         * @return Future<响应对象>
         */
        Future<R> process(T request);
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
    public interface Chain<T, R> extends ChainBase<T, Future<R>> {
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
