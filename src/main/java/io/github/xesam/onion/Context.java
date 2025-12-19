package io.github.xesam.onion;

import java.util.HashMap;
import java.util.Map;

/**
 * 上下文对象
 * 用于在拦截器链中传递数据
 *
 * @param <T> 请求类型
 * @author xesam
 */
public class Context<T> {

    private final T request;
    private final Map<String, Object> attributes = new HashMap<>();

    /**
     * 创建上下文对象
     *
     * @param request 请求对象
     */
    public Context(T request) {
        this.request = request;
    }

    /**
     * 获取请求对象
     *
     * @return 请求对象
     */
    public T getRequest() {
        return request;
    }

    /**
     * 设置属性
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
     * 获取属性
     *
     * @param key 属性键
     * @param <V> 属性值类型
     * @return 属性值
     */
    @SuppressWarnings("unchecked")
    public <V> V getAttribute(String key) {
        return (V) attributes.get(key);
    }

    /**
     * 获取属性，如果不存在则返回默认值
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
     * 获取属性，如果不存在则返回默认值
     *
     * @param key          属性键
     * @param defaultValue 默认值
     * @param <V>          属性值类型
     * @return 属性值或默认值
     */
    @SuppressWarnings("unchecked")
    public <V> V getAttributeOrDefault(String key, V defaultValue) {
        return getAttribute(key, defaultValue);
    }

    /**
     * 移除属性
     *
     * @param key 属性键
     * @return 上下文对象，用于链式调用
     */
    public Context<T> removeAttribute(String key) {
        attributes.remove(key);
        return this;
    }

    /**
     * 检查是否包含属性
     *
     * @param key 属性键
     * @return true 如果包含该属性，否则 false
     */
    public boolean containsAttribute(String key) {
        return attributes.containsKey(key);
    }
}