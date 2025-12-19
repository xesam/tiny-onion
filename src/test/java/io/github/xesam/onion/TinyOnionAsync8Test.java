package io.github.xesam.onion;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

/**
 * TinyOnionAsync8 类的单元测试
 */
@ExtendWith(MockitoExtension.class)
class TinyOnionAsync8Test {

    @Mock
    private TinyOnionAsync8.SyncInterceptor<String, String> mockSyncInterceptor;

    @Mock
    private TinyOnionAsync8.AsyncProcessor<String, String> mockAsyncProcessor;

    @Test
    void testBuilderCreation() {
        // 测试 Builder 创建
        TinyOnionAsync8.Builder<String, String> builder = new TinyOnionAsync8.Builder<>();
        assertNotNull(builder, "Builder should be created successfully");
    }

    @Test
    void testTemplateCreationWithAsyncProcessor() {
        // 创建模板，不需要配置mock，因为只是测试创建
        TinyOnionAsync8<String, String> template = new TinyOnionAsync8.Builder<String, String>()
                .processor(mockAsyncProcessor)
                .build();

        assertNotNull(template, "Template should be created successfully with async processor");
    }

    @Test
    void testTemplateCreationWithInterceptors() {
        // 创建模板，不需要配置mock，因为只是测试创建
        TinyOnionAsync8<String, String> template = new TinyOnionAsync8.Builder<String, String>()
                .addSyncInterceptor(mockSyncInterceptor)
                .addSyncInterceptor(mockSyncInterceptor)
                .processor(mockAsyncProcessor)
                .build();

        assertNotNull(template, "Template should be created successfully with interceptors");
    }

    @Test
    void testAsyncExecutionWithAsyncProcessor() throws Exception {
        // 准备测试数据
        String request = "test-request";
        String response = "test-response";

        // 配置 mock
        when(mockAsyncProcessor.process(anyString())).thenReturn(CompletableFuture.completedFuture(response));
        when(mockSyncInterceptor.intercept(any())).thenAnswer(invocation -> {
            TinyOnionAsync8.Chain<String, String> chain = invocation.getArgument(0);
            return chain.proceed(chain.request()).join();
        });

        // 创建模板
        TinyOnionAsync8<String, String> template = new TinyOnionAsync8.Builder<String, String>()
                .addSyncInterceptor(mockSyncInterceptor)
                .processor(mockAsyncProcessor)
                .build();

        // 执行异步请求
        CompletableFuture<String> resultFuture = template.execute(request);
        String result = resultFuture.join();

        // 验证结果
        assertEquals(response, result, "Result should match expected response");
        verify(mockSyncInterceptor, times(1)).intercept(any());
        verify(mockAsyncProcessor, times(1)).process(anyString());
    }

    @Test
    void testMultipleInterceptors() throws Exception {
        // 准备测试数据
        String request = "test-request";
        String response = "test-response";

        // 配置 mock
        when(mockAsyncProcessor.process(anyString())).thenReturn(CompletableFuture.completedFuture(response));
        when(mockSyncInterceptor.intercept(any())).thenAnswer(invocation -> {
            TinyOnionAsync8.Chain<String, String> chain = invocation.getArgument(0);
            return chain.proceed(chain.request()).join();
        });

        // 创建模板，添加多个拦截器
        TinyOnionAsync8<String, String> template = new TinyOnionAsync8.Builder<String, String>()
                .addSyncInterceptor(mockSyncInterceptor)
                .addSyncInterceptor(mockSyncInterceptor)
                .addSyncInterceptor(mockSyncInterceptor)
                .processor(mockAsyncProcessor)
                .build();

        // 执行异步请求
        CompletableFuture<String> resultFuture = template.execute(request);
        String result = resultFuture.join();

        // 验证结果
        assertEquals(response, result, "Result should match expected response");
        verify(mockSyncInterceptor, times(3)).intercept(any());
        verify(mockAsyncProcessor, times(1)).process(anyString());
    }

    @Test
    void testAsyncExecutionWithAsyncInterceptor() throws Exception {
        // 准备测试数据
        String request = "test-request";
        String response = "test-response";

        // 配置 mock
        TinyOnionAsync8.AsyncInterceptor<String, String> mockAsyncInterceptor = Mockito.mock(TinyOnionAsync8.AsyncInterceptor.class);
        when(mockAsyncProcessor.process(anyString())).thenReturn(CompletableFuture.completedFuture(response));
        when(mockAsyncInterceptor.intercept(any())).thenAnswer(invocation -> {
            TinyOnionAsync8.Chain<String, String> chain = invocation.getArgument(0);
            return chain.proceed(chain.request());
        });

        // 创建模板
        TinyOnionAsync8<String, String> template = new TinyOnionAsync8.Builder<String, String>()
                .addAsyncInterceptor(mockAsyncInterceptor)
                .processor(mockAsyncProcessor)
                .build();

        // 执行异步请求
        CompletableFuture<String> resultFuture = template.execute(request);
        String result = resultFuture.join();

        // 验证结果
        assertEquals(response, result, "Result should match expected response");
        verify(mockAsyncInterceptor, times(1)).intercept(any());
        verify(mockAsyncProcessor, times(1)).process(anyString());
    }

    @Test
    void testContext() throws Exception {
        // 准备测试数据
        String request = "test-request";
        String response = "test-response";

        // 配置 mock
        when(mockAsyncProcessor.process(anyString())).thenReturn(CompletableFuture.completedFuture(response));
        when(mockSyncInterceptor.intercept(any())).thenAnswer(invocation -> {
                TinyOnionAsync8.Chain<String, String> chain = invocation.getArgument(0);
                Context<String> context = chain.context();
                assertNotNull(context, "Context should be available");
                String req = chain.request();
                context.setAttribute("test-key", "test-value");
                return chain.proceed(req).join();
            });

        // 创建模板
        TinyOnionAsync8<String, String> template = new TinyOnionAsync8.Builder<String, String>()
                .addSyncInterceptor(mockSyncInterceptor)
                .processor(mockAsyncProcessor)
                .build();

        // 执行异步请求
        CompletableFuture<String> resultFuture = template.execute(request);
        String result = resultFuture.join();

        // 验证结果
        assertEquals(response, result, "Result should match expected response");
        verify(mockSyncInterceptor, times(1)).intercept(any());
        verify(mockAsyncProcessor, times(1)).process(anyString());
    }
}