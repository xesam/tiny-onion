package io.github.xesam.onion;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TinyOnion2 类的单元测试
 * 
 * @author xesam
 */
class TinyOnionCommonTest {

    @Test
    void testSyncProcessor() throws Exception {
        // 准备测试数据
        String request = "test-request";
        String expectedResponse = "processed: " + request;
        
        // 创建同步处理器
        TinyOnionCommon.Processor<String, String> syncProcessor = (req, next) -> {
            String result = expectedResponse;
            next.onSuccess(result);
        };
        
        // 创建拦截器
        TinyOnionCommon.Interceptor<String, String> loggingInterceptor = (chain, next) -> {
            String req = chain.request();
            System.out.println("Logging request: " + req);
            
            chain.proceed(req, new TinyOnionCommon.Next<String>() {
                @Override
                public void onSuccess(String result) {
                    System.out.println("Logging response: " + result);
                    next.onSuccess(result);
                }
                @Override
                public void onFailure(Exception e) {
                    next.onFailure(e);
                }
            });
        };
        
        // 构建TinyOnion2实例
        TinyOnionCommon<String, String> onion2 = new TinyOnionCommon.Builder<String, String>()
                .addInterceptor(loggingInterceptor)
                .processor(syncProcessor)
                .build();
        
        // 执行请求
        CountDownLatch latch = new CountDownLatch(1);
        final String[] response = new String[1];
        final Exception[] exception = new Exception[1];
        
        onion2.execute(request, new TinyOnionCommon.Next<String>() {
            @Override
            public void onSuccess(String result) {
                response[0] = result;
                latch.countDown();
            }
            @Override
            public void onFailure(Exception e) {
                exception[0] = e;
                latch.countDown();
            }
        });
        
        // 等待回调完成
        latch.await(1, TimeUnit.SECONDS);
        
        // 验证结果
        assertNull(exception[0], "No exception should be thrown");
        assertEquals(expectedResponse, response[0], "Sync processor should return expected response");
    }
    
    @Test
    void testAsyncProcessor() throws Exception {
        // 准备测试数据
        String request = "test-request";
        String expectedResponse = "async-processed: " + request;
        
        // 创建异步处理器
        TinyOnionCommon.Processor<String, String> asyncProcessor = (req, next) -> {
            CompletableFuture.supplyAsync(() -> {
                try {
                    TimeUnit.MILLISECONDS.sleep(100);
                    return expectedResponse;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                }
            }).thenAccept(next::onSuccess)
              .exceptionally(ex -> {
                  next.onFailure(ex instanceof Exception ? (Exception) ex : new RuntimeException(ex));
                  return null;
              });
        };
        
        // 构建TinyOnion2实例
        TinyOnionCommon<String, String> onion2 = new TinyOnionCommon.Builder<String, String>()
                .processor(asyncProcessor)
                .build();
        
        // 执行请求
        CountDownLatch latch = new CountDownLatch(1);
        final String[] response = new String[1];
        final Exception[] exception = new Exception[1];
        
        onion2.execute(request, new TinyOnionCommon.Next<String>() {
            @Override
            public void onSuccess(String result) {
                response[0] = result;
                latch.countDown();
            }
            @Override
            public void onFailure(Exception e) {
                exception[0] = e;
                latch.countDown();
            }
        });
        
        // 等待回调完成
        latch.await(2, TimeUnit.SECONDS);
        
        // 验证结果
        assertNull(exception[0], "No exception should be thrown");
        assertEquals(expectedResponse, response[0], "Async processor should return expected response");
    }
    
    @Test
    void testMultipleInterceptors() throws Exception {
        // 准备测试数据
        String request = "test-request";
        
        // 创建处理器
        TinyOnionCommon.Processor<String, String> processor = (req, next) -> {
            next.onSuccess(req);
        };
        
        // 创建多个拦截器
        TinyOnionCommon.Interceptor<String, String> interceptor1 = (chain, next) -> {
            String req = chain.request();
            chain.proceed("interceptor1-" + req, next);
        };
        
        TinyOnionCommon.Interceptor<String, String> interceptor2 = (chain, next) -> {
            String req = chain.request();
            chain.proceed("interceptor2-" + req, next);
        };
        
        TinyOnionCommon.Interceptor<String, String> interceptor3 = (chain, next) -> {
            String req = chain.request();
            chain.proceed("interceptor3-" + req, next);
        };
        
        // 构建TinyOnion2实例
        TinyOnionCommon<String, String> onion2 = new TinyOnionCommon.Builder<String, String>()
                .addInterceptor(interceptor1)
                .addInterceptor(interceptor2)
                .addInterceptor(interceptor3)
                .processor(processor)
                .build();
        
        // 执行请求
        CountDownLatch latch = new CountDownLatch(1);
        final String[] response = new String[1];
        final Exception[] exception = new Exception[1];
        
        onion2.execute(request, new TinyOnionCommon.Next<String>() {
            @Override
            public void onSuccess(String result) {
                response[0] = result;
                latch.countDown();
            }
            @Override
            public void onFailure(Exception e) {
                exception[0] = e;
                latch.countDown();
            }
        });
        
        // 等待回调完成
        latch.await(1, TimeUnit.SECONDS);
        
        // 验证结果
        String expected = "interceptor3-interceptor2-interceptor1-" + request;
        assertNull(exception[0], "No exception should be thrown");
        assertEquals(expected, response[0], "Multiple interceptors should execute in order");
    }
    
    @Test
    void testExceptionHandling() throws Exception {
        // 准备测试数据
        String request = "test-request";
        String expectedExceptionMessage = "Processor exception";
        
        // 创建抛出异常的处理器
        TinyOnionCommon.Processor<String, String> exceptionProcessor = (req, next) -> {
            next.onFailure(new RuntimeException(expectedExceptionMessage));
        };
        
        // 创建自定义异常处理器
        ExceptionHandler<String, String> customExceptionHandler = (req, context, e) -> {
            return "handled: " + e.getMessage();
        };
        
        // 构建TinyOnion2实例
        TinyOnionCommon<String, String> onion2 = new TinyOnionCommon.Builder<String, String>()
                .processor(exceptionProcessor)
                .exceptionHandler(customExceptionHandler)
                .build();
        
        // 执行请求
        CountDownLatch latch = new CountDownLatch(1);
        final String[] response = new String[1];
        final Exception[] exception = new Exception[1];
        
        onion2.execute(request, new TinyOnionCommon.Next<String>() {
            @Override
            public void onSuccess(String result) {
                response[0] = result;
                latch.countDown();
            }
            @Override
            public void onFailure(Exception e) {
                exception[0] = e;
                latch.countDown();
            }
        });
        
        // 等待回调完成
        latch.await(1, TimeUnit.SECONDS);
        
        // 验证结果
        String expected = "handled: " + expectedExceptionMessage;
        assertNull(exception[0], "Exception should be handled by custom exception handler");
        assertEquals(expected, response[0], "Exception should be handled by custom exception handler");
    }
    
    @Test
    void testAsyncExecution() throws Exception {
        // 准备测试数据
        String request = "test-request";
        String expectedResponse = "async-execution: " + request;
        
        // 创建异步处理器
        TinyOnionCommon.Processor<String, String> processor = (req, next) -> {
            CompletableFuture.supplyAsync(() -> {
                try {
                    TimeUnit.MILLISECONDS.sleep(50);
                    return expectedResponse;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                }
            }).thenAccept(next::onSuccess)
              .exceptionally(ex -> {
                  next.onFailure(ex instanceof Exception ? (Exception) ex : new RuntimeException(ex));
                  return null;
              });
        };
        
        // 构建TinyOnion2实例
        TinyOnionCommon<String, String> onion2 = new TinyOnionCommon.Builder<String, String>()
                .processor(processor)
                .build();
        
        // 执行多个异步请求
        CountDownLatch latch = new CountDownLatch(2);
        final String[] response1 = new String[1];
        final String[] response2 = new String[1];
        final Exception[] exception1 = new Exception[1];
        final Exception[] exception2 = new Exception[1];
        
        onion2.execute(request, new TinyOnionCommon.Next<String>() {
            @Override
            public void onSuccess(String result) {
                response1[0] = result;
                latch.countDown();
            }
            @Override
            public void onFailure(Exception e) {
                exception1[0] = e;
                latch.countDown();
            }
        });
        
        onion2.execute(request, new TinyOnionCommon.Next<String>() {
            @Override
            public void onSuccess(String result) {
                response2[0] = result;
                latch.countDown();
            }
            @Override
            public void onFailure(Exception e) {
                exception2[0] = e;
                latch.countDown();
            }
        });
        
        // 等待所有回调完成
        latch.await(2, TimeUnit.SECONDS);
        
        // 验证结果
        assertNull(exception1[0], "First async execution should not throw exception");
        assertNull(exception2[0], "Second async execution should not throw exception");
        assertEquals(expectedResponse, response1[0], "First async execution should return expected response");
        assertEquals(expectedResponse, response2[0], "Second async execution should return expected response");
    }
}