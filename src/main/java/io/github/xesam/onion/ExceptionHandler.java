package io.github.xesam.onion;

/**
 * 异常处理器接口。
 *
 * <p>当拦截器或核心处理器在执行过程中抛出异常时，框架会调用本接口将异常转换为一个降级响应。
 * 如果希望异常继续向外抛出，请抛出新异常（参见 {@link DefaultExceptionHandler}，它是默认实现）。</p>
 *
 * @param <T> 请求类型
 * @param <R> 响应类型
 */
public interface ExceptionHandler<T, R> {
    /**
     * 处理执行过程中发生的异常。
     *
     * @param request 请求对象
     * @param context 请求上下文
     * @param e       发生的异常
     * @return 降级响应对象
     */
    R handleException(T request, Context<T> context, Exception e);
}
