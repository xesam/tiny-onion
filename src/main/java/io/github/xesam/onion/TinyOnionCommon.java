package io.github.xesam.onion;

import java.util.ArrayList;
import java.util.List;

/**
 * 统一洋葱模型模板（版本2）
 * 支持同步和异步执行，保持拦截器的原始添加顺序
 * 使用统一的Processor接口，通过Next回调返回结果
 *
 * @param <T> 请求类型
 * @param <R> 响应类型
 * @author xesam
 */
public class TinyOnionCommon<T, R> {

    private final List<Interceptor<T, R>> interceptors;
    private final Processor<T, R> processor;
    private final ExceptionHandler<T, R> exceptionHandler;

    private TinyOnionCommon(Builder<T, R> builder) {
        this.interceptors = new ArrayList<>(builder.interceptors);
        this.processor = builder.processor;
        this.exceptionHandler = builder.exceptionHandler != null ? builder.exceptionHandler : new DefaultExceptionHandler<>();
    }

    /**
     * 执行请求，使用回调方式返回结果
     *
     * @param request  请求对象
     * @param callback 执行结果回调
     */
    public void execute(T request, Next<R> callback) {
        try {
            Context<T> context = new Context<>(request);
            RealInterceptorChain<T, R> chain = new RealInterceptorChain<>(interceptors, 0, request, context, processor, exceptionHandler);
            chain.proceed(request, callback);
        } catch (Exception e) {
            try {
                R result = exceptionHandler.handleException(request, new Context<>(request), e);
                callback.onSuccess(result);
            } catch (Exception handlerException) {
                callback.onFailure(new RuntimeException("Exception handler failed to handle exception", handlerException));
            }
        }
    }

    /**
     * 构建器
     */
    public static class Builder<T, R> {
        private final List<Interceptor<T, R>> interceptors = new ArrayList<>();
        private Processor<T, R> processor;
        private ExceptionHandler<T, R> exceptionHandler;

        /**
         * 添加拦截器
         *
         * @param interceptor 拦截器
         * @return 构建器
         */
        public Builder<T, R> addInterceptor(Interceptor<T, R> interceptor) {
            this.interceptors.add(interceptor);
            return this;
        }

        /**
         * 设置核心业务处理器
         *
         * @param processor 核心业务处理器
         * @return 构建器
         */
        public Builder<T, R> processor(Processor<T, R> processor) {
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
        public TinyOnionCommon<T, R> build() {
            if (processor == null) {
                throw new IllegalArgumentException("Processor must not be null");
            }
            return new TinyOnionCommon<>(this);
        }
    }

    /**
     * 实际的责任链实现（优化版本）
     * 复用当前实例，避免每次调用proceed都创建新对象
     */
    static class RealInterceptorChain<T, R> implements Chain<T, R> {
        private final List<Interceptor<T, R>> interceptors;
        private final Processor<T, R> processor;
        private final ExceptionHandler<T, R> exceptionHandler;
        private int index;
        private T request;
        private Context<T> context;

        RealInterceptorChain(List<Interceptor<T, R>> interceptors, int index, T request, Context<T> context, Processor<T, R> processor, ExceptionHandler<T, R> exceptionHandler) {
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
        public void proceed(T request, Next<R> next) {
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
                    // 执行核心处理器
                    try {
                        processor.process(request, new Next<R>() {
                            @Override
                            public void onSuccess(R result) {
                                next.onSuccess(result);
                            }

                            @Override
                            public void onFailure(Exception e) {
                                handleException(request, e, next);
                            }
                        });
                    } catch (Exception e) {
                        handleException(request, e, next);
                    }
                    return;
                }

                // 获取当前拦截器
                Interceptor<T, R> interceptor = interceptors.get(this.index - 1);

                // 执行异步拦截器，复用当前Chain实例
                try {
                    interceptor.intercept(this, new Next<R>() {
                        @Override
                        public void onSuccess(R result) {
                            next.onSuccess(result);
                        }

                        @Override
                        public void onFailure(Exception e) {
                            handleException(request, e, next);
                        }
                    });
                } catch (Exception e) {
                    handleException(request, e, next);
                }
            } finally {
                // 恢复状态，确保拦截器多次调用proceed时的正确性
                this.index = oldIndex;
                this.request = oldRequest;
                this.context = oldContext;
            }
        }

        /**
         * 处理异常，通过回调返回
         */
        private void handleException(T request, Exception e, Next<R> next) {
            try {
                R result = exceptionHandler.handleException(request, context, e);
                next.onSuccess(result);
            } catch (Exception handlerException) {
                next.onFailure(new RuntimeException("Exception handler failed to handle exception", handlerException));
            }
        }
    }

    /**
     * 处理器回调接口
     * 用于处理器返回结果或异常
     *
     * @param <R> 响应类型
     * @author xesam
     */
    public interface Next<R> {
        /**
         * 处理成功结果
         *
         * @param result 成功结果
         */
        void onSuccess(R result);

        /**
         * 处理失败异常
         *
         * @param e 失败异常
         */
        void onFailure(Exception e);
    }

    /**
     * 责任链接口
     * 用于在拦截器之间传递请求和上下文
     * 使用回调方式继续执行责任链
     *
     * @param <T> 请求类型
     * @param <R> 响应类型
     * @author xesam
     */
    public interface Chain<T, R> {

        /**
         * 获取当前请求对象
         *
         * @return 请求对象
         */
        T request();

        /**
         * 获取当前请求上下文
         *
         * @return 上下文对象
         */
        Context<T> context();

        /**
         * 继续执行责任链，使用回调方式返回结果
         *
         * @param request 请求对象
         * @param next    执行结果回调
         */
        void proceed(T request, Next<R> next);

    }

    /**
     * 拦截器接口
     * 异步拦截处理，通过回调返回响应对象
     *
     * @param <T> 请求类型
     * @param <R> 响应类型
     * @author xesam
     */
    public interface Interceptor<T, R> {
        /**
         * 异步拦截处理方法
         *
         * @param chain 责任链
         * @param next  执行结果回调
         * @throws Exception 执行过程中的异常
         */
        void intercept(Chain<T, R> chain, Next<R> next) throws Exception;

    }

    /**
     * 统一处理器接口
     * 支持同步和异步处理，通过Next回调返回结果
     *
     * @param <T> 请求类型
     * @param <R> 响应类型
     * @author xesam
     */
    public interface Processor<T, R> {
        /**
         * 处理请求，通过Next回调返回结果
         *
         * @param request 请求对象
         * @param next    回调接口，用于返回结果或异常
         */
        void process(T request, Next<R> next);
    }
}