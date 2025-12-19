package io.github.xesam.onion;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * 异步拦截器测试用例
 */
public class TinyOnionAsync8AsyncInterceptorTest {
    public static void main(String[] args) {
        // 定义简单的请求和响应类型
        class SimpleRequest {
            private final String message;
            
            public SimpleRequest(String message) {
                this.message = message;
            }
            
            @Override
            public String toString() {
                return "SimpleRequest{message='" + message + "'}";
            }
        }
        
        class SimpleResponse {
            private final String result;
            
            public SimpleResponse(String result) {
                this.result = result;
            }
            
            public String getResult() {
                return result;
            }
            
            @Override
            public String toString() {
                return "SimpleResponse{result='" + result + "'}";
            }
        }
        
        // 创建同步日志拦截器
        TinyOnionAsync8.SyncInterceptor<SimpleRequest, SimpleResponse> loggingSyncInterceptor = chain -> {
            SimpleRequest request = chain.request();
            System.out.println("→ [SyncLogging] Received request: " + request);
            
            long startTime = System.currentTimeMillis();
            
            // 执行下一个拦截器
            SimpleResponse response = chain.proceed(request).join();
            
            long endTime = System.currentTimeMillis();
            System.out.println("← [SyncLogging] Returning response: " + response + ", cost: " + (endTime - startTime) + "ms");
            return response;
        };
        
        // 创建异步耗时操作拦截器
        TinyOnionAsync8.AsyncInterceptor<SimpleRequest, SimpleResponse> asyncProcessingInterceptor = chain -> {
            SimpleRequest request = chain.request();
            System.out.println("→ [AsyncProcessing] Start async processing: " + request.message);
            
            // 模拟异步耗时操作
            CompletableFuture<String> processedFuture = CompletableFuture.supplyAsync(() -> {
                try {
                    System.out.println("  [AsyncProcessing] Processing in async thread...");
                    TimeUnit.MILLISECONDS.sleep(200); // 模拟200ms耗时操作
                    return "async-processed: " + request.message;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                }
            });
            
            // 等待处理完成，然后修改请求并继续执行责任链
            return processedFuture.thenCompose(processedData -> {
                SimpleRequest modifiedRequest = new SimpleRequest(processedData);
                System.out.println("  [AsyncProcessing] Modified request: " + modifiedRequest);
                
                // 使用异步proceed继续执行，转换为CompletableFuture
                Future<SimpleResponse> future = chain.proceed(modifiedRequest);
                return CompletableFuture.<SimpleResponse>supplyAsync(() -> {
                    try {
                        return future.get();
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }).thenApply(response -> {
                    System.out.println("← [AsyncProcessing] Received response: " + response);
                    // 修改响应
                    return new SimpleResponse("enhanced: " + response.getResult());
                });
            });
        };
        
        // 创建异步日志拦截器
        TinyOnionAsync8.AsyncInterceptor<SimpleRequest, SimpleResponse> asyncLoggingInterceptor = chain -> {
            SimpleRequest request = chain.request();
            System.out.println("→ [AsyncLogging] Received request: " + request);
            
            // 使用异步proceed继续执行，转换为CompletableFuture
            Future<SimpleResponse> future = chain.proceed(request);
            return CompletableFuture.supplyAsync(() -> {
                try {
                    SimpleResponse response = future.get();
                    System.out.println("← [AsyncLogging] Returning response: " + response);
                    return response;
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
        };
        
        // 创建异步处理器
        TinyOnionAsync8.AsyncProcessor<SimpleRequest, SimpleResponse> asyncProcessor = request -> {
            System.out.println("  [AsyncProcessor] Processing request: " + request.message);
            return CompletableFuture.supplyAsync(() -> {
                try {
                    TimeUnit.MILLISECONDS.sleep(100); // 模拟100ms耗时操作
                    return new SimpleResponse("async-final: " + request.message);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                }
            });
        };
        
        System.out.println("\n=== Test 2: Multiple Async Interceptors with Async Processor ===");
        // 构建洋葱模型 - 多个异步拦截器 + 异步处理器
        TinyOnionAsync8<SimpleRequest, SimpleResponse> model2 = new TinyOnionAsync8.Builder<SimpleRequest, SimpleResponse>()
                .addAsyncInterceptor(asyncLoggingInterceptor) // 异步拦截器1
                .addAsyncInterceptor(asyncProcessingInterceptor) // 异步拦截器2
                .addAsyncInterceptor(asyncLoggingInterceptor) // 异步拦截器3
                .processor(asyncProcessor) // 异步处理器
                .build();
        
        try {
            // 异步执行
            model2.execute(new SimpleRequest("test2"))
                    .thenAccept(response -> {
                        System.out.println("Async execution result: " + response);
                    })
                    .join();
        } catch (Exception e) {
            System.err.println("Test 2 failed: " + e.getMessage());
            e.printStackTrace();
        }
        
        System.out.println("\n=== Test 3: Mixed Interceptors (Sync + Async) ===");
        // 构建洋葱模型 - 混合拦截器 + 异步处理器
        TinyOnionAsync8<SimpleRequest, SimpleResponse> model3 = new TinyOnionAsync8.Builder<SimpleRequest, SimpleResponse>()
                .addSyncInterceptor(loggingSyncInterceptor) // 同步拦截器
                .addAsyncInterceptor(asyncProcessingInterceptor) // 异步拦截器
                .addSyncInterceptor(loggingSyncInterceptor) // 同步拦截器
                .processor(asyncProcessor) // 异步处理器
                .build();
        
        try {
            // 异步执行
            model3.execute(new SimpleRequest("test3"))
                    .thenAccept(response -> {
                        System.out.println("Async execution result: " + response);
                    })
                    .join();
        } catch (Exception e) {
            System.err.println("Test 3 failed: " + e.getMessage());
            e.printStackTrace();
        }
        
        System.out.println("\n✅ All tests completed!");
    }
}