package io.github.xesam.onion;

/**
 * V8洋葱模型抽象基类
 * 提取TinyOnion的共同逻辑
 * 处理拦截器链管理、构建器逻辑等
 *
 * @param <T> 请求类型
 * @param <F> 异步结果类型
 * @author xesam
 */
public abstract class AsyncOnionBase<T, F> {
    /**
     * 解包RuntimeException，获取原始异常
     */
    protected Exception unwrapRuntimeException(Exception e) {
        if (e instanceof RuntimeException && e.getCause() instanceof Exception) {
            return (Exception) e.getCause();
        }
        return e;
    }

    /**
     * 异步执行请求
     *
     * @param request 请求对象
     * @return 异步结果对象
     */
    public abstract F execute(T request);

    /**
     * 拦截器包装类，用于记录拦截器类型
     * 避免在执行时使用instanceof进行动态类型检查
     */
    protected static class InterceptorWrapper<T, R> implements InterceptorBase<T, R> {

        private final Type type;
        private final InterceptorBase<T, R> interceptor;

        /**
         * 创建拦截器包装类
         *
         * @param type        拦截器类型
         * @param interceptor 拦截器实例
         */
        protected InterceptorWrapper(Type type, InterceptorBase<T, R> interceptor) {
            this.type = type;
            this.interceptor = interceptor;
        }

        /**
         * 获取拦截器类型
         *
         * @return 拦截器类型
         */
        public Type getType() {
            return type;
        }

        /**
         * 获取原始拦截器实例
         *
         * @return 原始拦截器实例
         */
        public InterceptorBase<T, R> getInterceptor() {
            return interceptor;
        }
    }

    /**
     * 责任链接口
     * 用于在拦截器之间传递请求和上下文
     *
     * @param <T> 请求类型
     * @param <F> 响应类型
     * @author xesam
     */
    public interface ChainBase<T, F> {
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
         * 异步继续执行责任链
         *
         * @param request 请求对象
         * @return Future<响应对象>
         */
        F proceed(T request);
    }

    /**
     * 拦截器基类接口
     * 用于统一拦截器类型
     *
     * @author xesam
     */
    public interface InterceptorBase<T, R> {
        /**
         * 拦截器类型枚举
         */
        enum Type {
            SYNC, ASYNC
        }
        // 拦截器基类，用于统一拦截器类型
    }
}