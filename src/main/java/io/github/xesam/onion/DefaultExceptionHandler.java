package io.github.xesam.onion;

/**
 * 默认异常处理器。
 *
 * <p>默认行为是：如果原始异常本身是 {@link RuntimeException}，则原样抛出；
 * 否则将其包装为 {@link RuntimeException} 并保留原始异常作为 cause。
 * 这样既能保留异常的原始类型，又能统一以非受检异常的形式向上传播。</p>
 *
 * @param <T> 请求类型
 * @param <R> 响应类型
 */
public class DefaultExceptionHandler<T, R> implements ExceptionHandler<T, R> {
    @Override
    public R handleException(T request, Context<T> context, Exception e) {
        if (e instanceof RuntimeException) {
            throw (RuntimeException) e;
        }
        throw new RuntimeException(e);
    }
}
