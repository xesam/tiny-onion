package io.github.xesam.onion;

import java.util.ArrayList;
import java.util.List;

/**
 * 洋葱模型简化版本（v0B）
 * 优化版本：复用Chain实例，减少对象创建开销
 * 只支持同步拦截器和同步处理器
 * 支持Context和统一异常处理
 *
 * @param <T> 请求类型
 * @param <R> 响应类型
 *
 * @author xesam
 */
public class TinyOnion<T, R> {

    private final List<SyncOnionBase.Interceptor<T, R>> interceptors;
    private final SyncOnionBase.Processor<T, R> processor;
    private final ExceptionHandler<T, R> exceptionHandler;

    private TinyOnion(Builder<T, R> builder) {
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
        public TinyOnion<T, R> build() {
            if (processor == null) {
                throw new IllegalArgumentException("Processor must not be null");
            }
            return new TinyOnion<>(this);
        }
    }

    /**
     * 实际的责任链实现（优化版本）
     * 复用当前实例，避免每次调用proceed都创建新对象
     */
    private static class RealInterceptorChain<T, R> implements SyncOnionBase.Chain<T, R> {
        private final List<SyncOnionBase.Interceptor<T, R>> interceptors;
        private final SyncOnionBase.Processor<T, R> processor;
        private int index;
        private T request;
        private Context<T> context;

        RealInterceptorChain(List<SyncOnionBase.Interceptor<T, R>> interceptors, int index, T request, SyncOnionBase.Processor<T, R> processor, Context<T> context) {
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
        public R proceed(T request) throws Exception {
            // 保存当前状态，用于支持拦截器多次调用proceed的情况
            int oldIndex = this.index;
            T oldRequest = this.request;
            Context<T> oldContext = this.context;
            
            try {
                // 更新状态
                this.index++;
                this.request = request;
                this.context = new Context<>(request);
                
                // 如果已经处理完所有拦截器，执行核心处理器
                if (this.index > interceptors.size()) {
                    return processor.process(request);
                }

                // 获取当前拦截器
                SyncOnionBase.Interceptor<T, R> interceptor = interceptors.get(this.index - 1);
                
                // 执行当前拦截器，复用当前Chain实例
                return interceptor.intercept(this);
            } finally {
                // 恢复状态，确保拦截器多次调用proceed时的正确性
                this.index = oldIndex;
                this.request = oldRequest;
                this.context = oldContext;
            }
        }
    }
}