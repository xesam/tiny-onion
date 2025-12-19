package io.github.xesam.onion;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TinyOnion0 类的单元测试
 * 测试简化版本的洋葱模型功能
 *
 * @author xesam
 */
class TinyOnionCompatTest {

    @Test
    void testSyncProcessor() throws Exception {
        // 准备测试数据
        String request = "test-request";
        String expectedResponse = "processed: " + request;
        
        // 创建同步处理器
        SyncOnionBase.Processor<String, String> syncProcessor = req -> {
            return expectedResponse;
        };
        
        // 构建TinyOnion0实例
        TinyOnionCompat<String, String> onion0 = new TinyOnionCompat.Builder<String, String>()
                .processor(syncProcessor)
                .build();
        
        // 执行同步请求
        String response = onion0.execute(request);
        
        // 验证结果
        assertEquals(expectedResponse, response, "Sync processor should return expected response");
    }
    
    @Test
    void testMultipleInterceptors() throws Exception {
        // 准备测试数据
        String request = "test-request";
        
        // 创建处理器
        SyncOnionBase.Processor<String, String> processor = req -> {
            return req;
        };
        
        // 创建多个拦截器
        SyncOnionBase.Interceptor<String, String> interceptor1 = chain -> {
            String req = chain.request();
            return chain.proceed("interceptor1-" + req);
        };
        
        SyncOnionBase.Interceptor<String, String> interceptor2 = chain -> {
            String req = chain.request();
            return chain.proceed("interceptor2-" + req);
        };
        
        SyncOnionBase.Interceptor<String, String> interceptor3 = chain -> {
            String req = chain.request();
            return chain.proceed("interceptor3-" + req);
        };
        
        // 构建TinyOnion0实例
        TinyOnionCompat<String, String> onion0 = new TinyOnionCompat.Builder<String, String>()
                .addInterceptor(interceptor1)
                .addInterceptor(interceptor2)
                .addInterceptor(interceptor3)
                .processor(processor)
                .build();
        
        // 执行请求
        String response = onion0.execute(request);
        
        // 验证结果
        String expected = "interceptor3-interceptor2-interceptor1-" + request;
        assertEquals(expected, response, "Multiple interceptors should execute in order");
    }
    
    @Test
    void testExceptionHandling() throws Exception {
        // 准备测试数据
        String request = "test-request";
        String expectedExceptionMessage = "Processor exception";
        
        // 创建抛出异常的处理器
        SyncOnionBase.Processor<String, String> exceptionProcessor = req -> {
            throw new RuntimeException(expectedExceptionMessage);
        };
        
        // 构建TinyOnion0实例
        TinyOnionCompat<String, String> onion0 = new TinyOnionCompat.Builder<String, String>()
                .processor(exceptionProcessor)
                .build();
        
        // 验证异常抛出
        Exception exception = assertThrows(RuntimeException.class, () -> {
            onion0.execute(request);
        });
        
        // 检查异常链，确保原始异常被正确包装
        assertTrue(exception.getMessage().contains("Unexpected exception occurred"));
        assertNotNull(exception.getCause());
        assertEquals(expectedExceptionMessage, exception.getCause().getMessage());
    }
    
    @Test
    void testExecutionOrder() throws Exception {
        // 准备测试数据
        String request = "test-request";
        StringBuilder executionOrder = new StringBuilder();
        
        // 创建处理器
        SyncOnionBase.Processor<String, String> processor = req -> {
            executionOrder.append("processor;");
            return "result";
        };
        
        // 创建多个拦截器
        SyncOnionBase.Interceptor<String, String> interceptor1 = chain -> {
            executionOrder.append("interceptor1-start;");
            String result = chain.proceed(chain.request());
            executionOrder.append("interceptor1-end;");
            return result;
        };
        
        SyncOnionBase.Interceptor<String, String> interceptor2 = chain -> {
            executionOrder.append("interceptor2-start;");
            String result = chain.proceed(chain.request());
            executionOrder.append("interceptor2-end;");
            return result;
        };
        
        // 构建TinyOnion0实例
        TinyOnionCompat<String, String> onion0 = new TinyOnionCompat.Builder<String, String>()
                .addInterceptor(interceptor1)
                .addInterceptor(interceptor2)
                .processor(processor)
                .build();
        
        // 执行请求
        onion0.execute(request);
        
        // 验证执行顺序：洋葱模型应该是外到内，再内到外
        String expectedOrder = "interceptor1-start;interceptor2-start;processor;interceptor2-end;interceptor1-end;";
        assertEquals(expectedOrder, executionOrder.toString(), "Execution order should follow onion model");
    }
    
    @Test
    void testEmptyInterceptors() throws Exception {
        // 准备测试数据
        String request = "test-request";
        String expectedResponse = "processed: " + request;
        
        // 创建处理器
        SyncOnionBase.Processor<String, String> processor = req -> {
            return expectedResponse;
        };
        
        // 构建TinyOnion0实例，不添加任何拦截器
        TinyOnionCompat<String, String> onion0 = new TinyOnionCompat.Builder<String, String>()
                .processor(processor)
                .build();
        
        // 执行请求
        String response = onion0.execute(request);
        
        // 验证结果
        assertEquals(expectedResponse, response, "Should work without interceptors");
    }
}