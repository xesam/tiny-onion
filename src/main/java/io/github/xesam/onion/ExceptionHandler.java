package io.github.xesam.onion;

/**
 * 异常处理器接口
 * 用于处理执行过程中发生的异常
 *
 * @param <T> 请求类型
 * @param <R> 响应类型
 * @author xesam
 */
public interface ExceptionHandler<T, R> {
    /**
     * 处理异常
     *
     * @param request 请求对象
     * @param context 请求上下文
     * @param e       发生的异常
     * @return 响应对象
     */
    R handleException(T request, Context<T> context, Exception e);
}