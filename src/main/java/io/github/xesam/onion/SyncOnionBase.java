package io.github.xesam.onion;

public class SyncOnionBase {
    /**
     * 同步拦截器接口
     * 用于拦截请求并处理
     *
     * @param <T> 请求类型
     * @param <R> 响应类型
     * @author xesam
     */
    public interface Interceptor<T, R> {
        /**
         * 拦截请求，处理后继续执行责任链
         *
         * @param chain 责任链对象
         * @return 响应对象
         * @throws Exception 处理过程中的异常
         */
        R intercept(Chain<T, R> chain) throws Exception;
    }

    /**
     * 同步处理器接口
     * 最简单的处理器实现，直接返回结果
     *
     * @param <T> 请求类型
     * @param <R> 响应类型
     * @author xesam
     */
    public interface Processor<T, R> {
        /**
         * 处理请求，同步返回结果
         *
         * @param request 请求对象
         * @return 响应对象
         * @throws Exception 处理过程中的异常
         */
        R process(T request) throws Exception;
    }

    /**
     * 同步责任链接口
     * 用于在拦截器之间传递请求和上下文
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
         * 继续执行责任链，同步返回结果
         *
         * @param request 请求对象
         * @return 响应对象
         * @throws Exception 执行过程中的异常
         */
        R proceed(T request) throws Exception;
    }
}
