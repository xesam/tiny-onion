package io.github.xesam.onion;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Context 类的单元测试
 */
class ContextTest {

    @Test
    void testContextCreation() {
        // 准备测试数据
        String request = "test-request";
        
        // 创建 Context 对象
        Context<String> context = new Context<>(request);
        
        // 验证请求对象
        assertEquals(request, context.getRequest(), "Context should return the original request");
    }

    @Test
    void testAttributeSettingAndGetting() {
        // 准备测试数据
        String request = "test-request";
        String key = "test-key";
        String value = "test-value";
        
        // 创建 Context 对象
        Context<String> context = new Context<>(request);
        
        // 设置属性
        context.setAttribute(key, value);
        
        // 获取属性
        assertEquals(value, context.getAttribute(key), "Context should return the set attribute value");
    }

    @Test
    void testAttributeWithDefaultValue() {
        // 准备测试数据
        String request = "test-request";
        String key = "non-existent-key";
        String defaultValue = "default-value";
        
        // 创建 Context 对象
        Context<String> context = new Context<>(request);
        
        // 获取不存在的属性，使用默认值
        assertEquals(defaultValue, context.getAttribute(key, defaultValue), "Context should return default value for non-existent attribute");
    }

    @Test
    void testAttributeRemoval() {
        // 准备测试数据
        String request = "test-request";
        String key = "test-key";
        String value = "test-value";
        
        // 创建 Context 对象
        Context<String> context = new Context<>(request);
        
        // 设置属性
        context.setAttribute(key, value);
        
        // 验证属性存在
        assertEquals(value, context.getAttribute(key), "Context should return the set attribute value");
        
        // 移除属性
        context.removeAttribute(key);
        
        // 验证属性已移除
        assertNull(context.getAttribute(key), "Context should return null for removed attribute");
    }

    @Test
    void testAttributeContains() {
        // 准备测试数据
        String request = "test-request";
        String key = "test-key";
        String value = "test-value";
        
        // 创建 Context 对象
        Context<String> context = new Context<>(request);
        
        // 验证属性不存在
        assertFalse(context.containsAttribute(key), "Context should not contain attribute before setting");
        
        // 设置属性
        context.setAttribute(key, value);
        
        // 验证属性存在
        assertTrue(context.containsAttribute(key), "Context should contain attribute after setting");
        
        // 移除属性
        context.removeAttribute(key);
        
        // 验证属性不存在
        assertFalse(context.containsAttribute(key), "Context should not contain attribute after removal");
    }
}
