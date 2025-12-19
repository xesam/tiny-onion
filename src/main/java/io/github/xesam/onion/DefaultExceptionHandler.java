package io.github.xesam.onion;

/**
 * 默认异常处理器实现
 * 当发生异常时，直接抛出RuntimeException
 *
 * @param <T> 请求类型
 * @param <R> 响应类型
 * @author xesam
 */
public class DefaultExceptionHandler<T, R> implements ExceptionHandler<T, R> {
    @Override
    public R handleException(T request, Context<T> context, Exception e) {
        throw new RuntimeException("Unexpected exception occurred", e);
    }
}