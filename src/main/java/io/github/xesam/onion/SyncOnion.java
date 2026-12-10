package io.github.xesam.onion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 同步洋葱模型。
 *
 * <p>提供同步执行的心智模型：拦截器与核心处理器都直接返回响应对象（{@code R}），
 * {@link Chain#proceed(Object)} 在当前线程同步展开整个下游链。</p>
 *
 * <p>实例是不可变的、线程安全的：{@code execute} 可以被多个线程并发调用，
 * 每次调用都会创建一个全新的责任链与上下文，请求之间互不干扰。</p>
 *
 * <pre>{@code
 * SyncOnion<String, String> onion = new SyncOnion.Builder<String, String>()
 *     .addInterceptor(chain -> {
 *         // 前置逻辑
 *         String result = chain.proceed(chain.request());
 *         // 后置逻辑
 *         return result;
 *     })
 *     .processor(req -> "processed: " + req)
 *     .build();
 *
 * String response = onion.execute("hello");
 * }</pre>
 *
 * @param <T> 请求类型
 * @param <R> 响应类型
 * @author xesam
 */
public class SyncOnion<T, R> {

    private final List<Interceptor<T, R>> interceptors;
    private final Processor<T, R> processor;
    private final ExceptionHandler<T, R> exceptionHandler;

    private SyncOnion(Builder<T, R> builder) {
        this.interceptors = Collections.unmodifiableList(new ArrayList<>(builder.interceptors));
        this.processor = builder.processor;
        this.exceptionHandler = builder.exceptionHandler != null
                ? builder.exceptionHandler
                : new DefaultExceptionHandler<>();
    }

    /**
     * 同步执行请求。
     *
     * @param request 请求对象
     * @return 响应对象
     */
    public R execute(T request) {
        Context<T> context = new Context<>(request);
        RealChain<T, R> chain = new RealChain<>(interceptors, 0, request, processor, context);
        try {
            return chain.proceed(request);
        } catch (RuntimeException e) {
            return exceptionHandler.handleException(request, context, e);
        } catch (Exception e) {
            return exceptionHandler.handleException(request, context, e);
        }
    }

    /**
     * 拦截器接口。
     *
     * @param <T> 请求类型
     * @param <R> 响应类型
     */
    public interface Interceptor<T, R> {
        /**
         * 拦截请求，处理后继续执行责任链。
         *
         * @param chain 责任链对象
         * @return 响应对象
         * @throws Exception 处理过程中的异常
         */
        R intercept(Chain<T, R> chain) throws Exception;
    }

    /**
     * 处理器接口。
     *
     * @param <T> 请求类型
     * @param <R> 响应类型
     */
    public interface Processor<T, R> {
        /**
         * 处理请求，同步返回结果。
         *
         * @param request 请求对象
         * @return 响应对象
         * @throws Exception 处理过程中的异常
         */
        R process(T request) throws Exception;
    }

    /**
     * 责任链接口。
     *
     * @param <T> 请求类型
     * @param <R> 响应类型
     */
    public interface Chain<T, R> {
        /**
         * 获取当前请求对象。
         *
         * @return 请求对象
         */
        T request();

        /**
         * 获取请求上下文。
         *
         * @return 上下文对象
         */
        Context<T> context();

        /**
         * 继续执行责任链，同步返回结果。
         *
         * @param request 请求对象，允许拦截器改写请求并向下游传递
         * @return 响应对象
         * @throws Exception 执行过程中的异常
         */
        R proceed(T request) throws Exception;
    }

    /**
     * 构建器。
     */
    public static class Builder<T, R> {
        private final List<Interceptor<T, R>> interceptors = new ArrayList<>();
        private Processor<T, R> processor;
        private ExceptionHandler<T, R> exceptionHandler;

        /**
         * 添加拦截器。
         *
         * @param interceptor 拦截器
         * @return 构建器
         */
        public Builder<T, R> addInterceptor(Interceptor<T, R> interceptor) {
            if (interceptor == null) {
                throw new IllegalArgumentException("Interceptor must not be null");
            }
            this.interceptors.add(interceptor);
            return this;
        }

        /**
         * 设置核心业务处理器。
         *
         * @param processor 核心业务处理器
         * @return 构建器
         */
        public Builder<T, R> processor(Processor<T, R> processor) {
            this.processor = processor;
            return this;
        }

        /**
         * 设置异常处理器。
         *
         * @param exceptionHandler 异常处理器
         * @return 构建器
         */
        public Builder<T, R> exceptionHandler(ExceptionHandler<T, R> exceptionHandler) {
            this.exceptionHandler = exceptionHandler;
            return this;
        }

        /**
         * 构建洋葱模型实例。
         *
         * @return 洋葱模型实例
         */
        public SyncOnion<T, R> build() {
            if (processor == null) {
                throw new IllegalArgumentException("Processor must not be null");
            }
            return new SyncOnion<>(this);
        }
    }

    /**
     * 不可变的责任链实现。
     *
     * <p>每次 {@code proceed} 都会创建一个新的 {@code RealChain} 实例，持有不可变的
     * {@code index}、{@code request}、{@code context}。这样避免了可变状态带来的并发问题，
     * 也天然禁止了拦截器多次调用 {@code proceed} 造成的状态污染。</p>
     */
    private static class RealChain<T, R> implements Chain<T, R> {
        private final List<Interceptor<T, R>> interceptors;
        private final int index;
        private final T request;
        private final Processor<T, R> processor;
        private final Context<T> context;

        RealChain(List<Interceptor<T, R>> interceptors, int index, T request, Processor<T, R> processor, Context<T> context) {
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
            if (index >= interceptors.size()) {
                return processor.process(request);
            }
            Interceptor<T, R> interceptor = interceptors.get(index);
            RealChain<T, R> next = new RealChain<>(interceptors, index + 1, request, processor, context);
            return interceptor.intercept(next);
        }
    }
}
