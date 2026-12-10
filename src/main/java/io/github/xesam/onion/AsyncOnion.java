package io.github.xesam.onion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 异步洋葱模型。
 *
 * <p>提供异步执行的心智模型：拦截器与核心处理器都返回 {@link CompletableFuture}，
 * 通过链式调用串联下游（拦截器可用 {@code thenApply} / {@code thenCompose} 自行组合后置逻辑），
 * 天然支持真异步、短路与异常传播。</p>
 *
 * <p>实例是不可变的、线程安全的：{@code execute} 可以被多个线程并发调用，
 * 每次调用都会创建一个全新的责任链与上下文，请求之间互不干扰。</p>
 *
 * <pre>{@code
 * AsyncOnion<String, String> onion = new AsyncOnion.Builder<String, String>()
 *     .addInterceptor(chain ->
 *         chain.proceed(chain.request())
 *              .thenApply(result -> { /* 后置逻辑 * / return result; }))
 *     .processor(req -> CompletableFuture.completedFuture("processed: " + req))
 *     .build();
 *
 * String response = onion.execute("hello").join();
 * }</pre>
 *
 * @param <T> 请求类型
 * @param <R> 响应类型
 * @author xesam
 */
public class AsyncOnion<T, R> {

    private final List<Interceptor<T, R>> interceptors;
    private final Processor<T, R> processor;
    private final ExceptionHandler<T, R> exceptionHandler;

    private AsyncOnion(Builder<T, R> builder) {
        this.interceptors = Collections.unmodifiableList(new ArrayList<>(builder.interceptors));
        this.processor = builder.processor;
        this.exceptionHandler = builder.exceptionHandler != null
                ? builder.exceptionHandler
                : new DefaultExceptionHandler<>();
    }

    /**
     * 异步执行请求。
     *
     * <p>返回的 {@link CompletableFuture} 在出错时统一以 {@code CompletionException}
     * （或 {@code join} 视为运行时异常）包裹原始异常，调用方通过解包或 {@code handle}
     * 统一处理异常。</p>
     *
     * @param request 请求对象
     * @return 异步结果
     */
    public CompletableFuture<R> execute(T request) {
        Context<T> context = new Context<>(request);
        RealChain<T, R> chain = new RealChain<>(interceptors, 0, request, processor, context);
        return chain.proceed(request).handle((result, throwable) -> {
            if (throwable == null) {
                return result;
            }
            return exceptionHandler.handleException(request, context, toException(throwable));
        });
    }

    private static Exception toException(Throwable t) {
        // 解包 CompletableFuture 链路可能叠加的 CompletionException，暴露原始业务异常
        Throwable cause = t;
        while (cause instanceof java.util.concurrent.CompletionException && cause.getCause() != null) {
            cause = cause.getCause();
        }
        if (cause instanceof Exception) {
            return (Exception) cause;
        }
        return new RuntimeException(cause);
    }

    /**
     * 拦截器接口。
     *
     * @param <T> 请求类型
     * @param <R> 响应类型
     */
    public interface Interceptor<T, R> {
        /**
         * 异步拦截处理，返回响应的 CompletableFuture。
         *
         * @param chain 责任链
         * @return 异步结果
         */
        CompletableFuture<R> intercept(Chain<T, R> chain);
    }

    /**
     * 处理器接口。
     *
     * @param <T> 请求类型
     * @param <R> 响应类型
     */
    public interface Processor<T, R> {
        /**
         * 异步处理请求。
         *
         * @param request 请求对象
         * @return 异步结果
         */
        CompletableFuture<R> process(T request);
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
         * 继续执行责任链，异步返回结果。
         *
         * @param request 请求对象，允许拦截器改写请求并向下游传递
         * @return 异步结果
         */
        CompletableFuture<R> proceed(T request);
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
        public AsyncOnion<T, R> build() {
            if (processor == null) {
                throw new IllegalArgumentException("Processor must not be null");
            }
            return new AsyncOnion<>(this);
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
        public CompletableFuture<R> proceed(T request) {
            if (index >= interceptors.size()) {
                try {
                    return processor.process(request);
                } catch (Exception e) {
                    CompletableFuture<R> future = new CompletableFuture<>();
                    future.completeExceptionally(e);
                    return future;
                }
            }
            Interceptor<T, R> interceptor = interceptors.get(index);
            RealChain<T, R> next = new RealChain<>(interceptors, index + 1, request, processor, context);
            CompletableFuture<R> result;
            try {
                result = interceptor.intercept(next);
            } catch (Exception e) {
                CompletableFuture<R> future = new CompletableFuture<>();
                future.completeExceptionally(e);
                return future;
            }
            if (result == null) {
                CompletableFuture<R> future = new CompletableFuture<>();
                future.completeExceptionally(new NullPointerException("Interceptor returned null: " + interceptor));
                return future;
            }
            return result;
        }
    }
}
