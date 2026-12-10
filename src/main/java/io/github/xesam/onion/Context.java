package io.github.xesam.onion;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 请求上下文对象。
 *
 * <p>在整个拦截器链中共享同一份实例：任何拦截器写入的属性，下游拦截器与核心处理器都能读到。
 * 内部使用 {@link ConcurrentHashMap} 存储属性，因此可以被并发安全地访问。</p>
 *
 * <p>每次执行请求时由框架创建一个全新的 {@code Context} 实例，不同请求之间绝不共享，
 * 从而保证请求之间的上下文隔离。</p>
 *
 * @param <T> 请求类型
 * @author xesam
 */
public class Context<T> {

    private final T request;
    private final Map<String, Object> attributes = new ConcurrentHashMap<>();

    /**
     * 创建上下文对象。
     *
     * @param request 请求对象
     */
    public Context(T request) {
        this.request = request;
    }

    /**
     * 获取请求对象。
     *
     * @return 请求对象
     */
    public T getRequest() {
        return request;
    }

    /**
     * 设置属性。
     *
     * @param key   属性键
     * @param value 属性值
     * @return 上下文对象，用于链式调用
     */
    public Context<T> setAttribute(String key, Object value) {
        attributes.put(key, value);
        return this;
    }

    /**
     * 获取属性。
     *
     * @param key 属性键
     * @param <V> 属性值类型
     * @return 属性值，不存在时返回 {@code null}
     */
    @SuppressWarnings("unchecked")
    public <V> V getAttribute(String key) {
        return (V) attributes.get(key);
    }

    /**
     * 获取属性，不存在时返回默认值。
     *
     * @param key          属性键
     * @param defaultValue 默认值
     * @param <V>          属性值类型
     * @return 属性值或默认值
     */
    @SuppressWarnings("unchecked")
    public <V> V getAttribute(String key, V defaultValue) {
        return (V) attributes.getOrDefault(key, defaultValue);
    }

    /**
     * 移除属性。
     *
     * @param key 属性键
     * @return 上下文对象，用于链式调用
     */
    public Context<T> removeAttribute(String key) {
        attributes.remove(key);
        return this;
    }

    /**
     * 检查是否包含属性。
     *
     * @param key 属性键
     * @return 包含该属性时返回 {@code true}
     */
    public boolean containsAttribute(String key) {
        return attributes.containsKey(key);
    }
}
