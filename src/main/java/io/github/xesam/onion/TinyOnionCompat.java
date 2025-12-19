package io.github.xesam.onion;

import java.util.ArrayList;
import java.util.List;

/**
 * 洋葱模型简化版本（v0）
 * 只支持同步拦截器和同步处理器
 * 支持Context和统一异常处理
 *
 * @param <T> 请求类型
 * @param <R> 响应类型
 *
 * @author xesam
 */
public class TinyOnionCompat<T, R> {

    private final List<SyncOnionBase.Interceptor<T, R>> interceptors;
    private final SyncOnionBase.Processor<T, R> processor;
    private final ExceptionHandler<T, R> exceptionHandler;

    private TinyOnionCompat(Builder<T, R> builder) {
        this.interceptors = new ArrayList<>(builder.interceptors);
        this.processor = builder.processor;
        this.exceptionHandler = builder.exceptionHandler != null ? builder.exceptionHandler : new DefaultExceptionHandler<>();
    }

    /**
     * 同步执行请求
     *
     * @param request 请求对象
     * @return 响应对象
     */
    public R execute(T request) {
        try {
            // 创建上下文对象
            Context<T> context = new Context<>(request);
            RealInterceptorChain<T, R> chain = new RealInterceptorChain<>(interceptors, 0, request, processor, context);
            return chain.proceed(request);
        } catch (Exception e) {
            // 处理执行过程中的异常
            Context<T> context = new Context<>(request);
            return exceptionHandler.handleException(request, context, e);
        }
    }

    /**
     * 构建器
     */
    public static class Builder<T, R> {
        private final List<SyncOnionBase.Interceptor<T, R>> interceptors = new ArrayList<>();
        private SyncOnionBase.Processor<T, R> processor;
        private ExceptionHandler<T, R> exceptionHandler;

        /**
         * 添加拦截器
         *
         * @param interceptor 拦截器
         * @return 构建器
         */
        public Builder<T, R> addInterceptor(SyncOnionBase.Interceptor<T, R> interceptor) {
            this.interceptors.add(interceptor);
            return this;
        }

        /**
         * 设置核心业务处理器
         *
         * @param processor 核心业务处理器
         * @return 构建器
         */
        public Builder<T, R> processor(SyncOnionBase.Processor<T, R> processor) {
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
        public TinyOnionCompat<T, R> build() {
            if (processor == null) {
                throw new IllegalArgumentException("Processor must not be null");
            }
            return new TinyOnionCompat<>(this);
        }
    }

    /**
     * 实际的责任链实现
     */
    private static class RealInterceptorChain<T, R> implements SyncOnionBase.Chain<T, R> {
        private final List<SyncOnionBase.Interceptor<T, R>> interceptors;
        private final int index;
        private final T request;
        private final SyncOnionBase.Processor<T, R> processor;
        private final Context<T> context;

        RealInterceptorChain(List<SyncOnionBase.Interceptor<T, R>> interceptors, int index, T request, SyncOnionBase.Processor<T, R> processor, Context<T> context) {
            this.interceptors = interceptors;
            this.index = index;
            this.request = request;
            this.processor = processor;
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
        public R proceed(T request) throws Exception {
            // 如果已经处理完所有拦截器，执行核心处理器
            if (index >= interceptors.size()) {
                return processor.process(request);
            }

            // 获取当前拦截器
            SyncOnionBase.Interceptor<T, R> interceptor = interceptors.get(index);

            // 创建下一个责任链实例
            RealInterceptorChain<T, R> next = new RealInterceptorChain<>(interceptors, index + 1, request, processor, context);

            // 执行当前拦截器
            return interceptor.intercept(next);
        }
    }
}