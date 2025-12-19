package io.github.xesam.onion;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * 统一洋葱模型模板使用示例
 * 演示：
 * - 同步拦截器的使用
 * - 异步processor的使用
 * - 同步执行和异步执行
 */
public class TinyOnionAsync8MockHttpExample {

    public static void main(String[] args) {
        // 1. 创建请求和响应模型
        class MyRequest {
            private final String url;
            private final String method;
            private final String data;
            private final String token;

            public MyRequest(String url, String method, String data, String token) {
                this.url = url;
                this.method = method;
                this.data = data;
                this.token = token;
            }

            @Override
            public String toString() {
                return "MyRequest{" +
                        "url='" + url + '\'' +
                        ", method='" + method + '\'' +
                        ", data='" + data + '\'' +
                        ", token='" + token + '\'' +
                        '}';
            }
        }

        class MyResponse {
            private final int code;
            private final String message;
            private final String result;

            public MyResponse(int code, String message, String result) {
                this.code = code;
                this.message = message;
                this.result = result;
            }

            @Override
            public String toString() {
                return "MyResponse{" +
                        "code=" + code +
                        ", message='" + message + '\'' +
                        ", result='" + result + '\'' +
                        '}';
            }
        }

        // 2. 创建同步拦截器
        // 日志拦截器
        TinyOnionAsync8.SyncInterceptor<MyRequest, MyResponse> loggingSyncInterceptor = chain -> {
            MyRequest request = chain.request();
            System.out.println("→ [LoggingInterceptor] Received request: " + request);
            
            long startTime = System.currentTimeMillis();
            
            // 直接调用下一个拦截器，同步获取结果
            MyResponse response = chain.proceed(request).join();
            
            long endTime = System.currentTimeMillis();
            System.out.println("← [LoggingInterceptor] Returning response: " + response + ", cost: " + (endTime - startTime) + "ms");
            
            return response;
        };

        // 认证拦截器
        TinyOnionAsync8.SyncInterceptor<MyRequest, MyResponse> authSyncInterceptor = chain -> {
            MyRequest request = chain.request();
            System.out.println("→ [AuthInterceptor] Checking authentication: " + request.token);
            
            // 简单认证逻辑
            if (request.token == null || request.token.isEmpty()) {
                System.out.println("← [AuthInterceptor] Authentication failed: token is missing");
                return new MyResponse(401, "Unauthorized", "Authentication failed");
            }
            
            System.out.println("  [AuthInterceptor] Authentication passed");
            
            // 直接继续执行责任链，同步获取结果
            return chain.proceed(request).join();
        };

        // 数据转换拦截器
        TinyOnionAsync8.SyncInterceptor<MyRequest, MyResponse> dataTransformSyncInterceptor = chain -> {
            MyRequest request = chain.request();
            System.out.println("→ [DataTransformInterceptor] Transforming data: " + request.data);
            
            // 修改请求数据
            MyRequest transformedRequest = new MyRequest(
                    request.url,
                    request.method,
                    "transformed:" + request.data,
                    request.token
            );
            
            // 直接继续执行责任链，同步获取结果
            MyResponse response = chain.proceed(transformedRequest).join();
            
            // 修改响应数据
            MyResponse transformedResponse = new MyResponse(
                    response.code,
                    response.message,
                    "processed:" + response.result
            );
            
            System.out.println("← [DataTransformInterceptor] Transformed response: " + transformedResponse);
            return transformedResponse;
        };

        // 3. 创建异步核心业务处理器
        TinyOnionAsync8.AsyncProcessor<MyRequest, MyResponse> asyncProcessor = request -> {
            System.out.println("→ [AsyncProcessor] Processing request: " + request);
            
            // 模拟异步业务处理：延迟500ms
            return CompletableFuture.supplyAsync(() -> {
                try {
                    TimeUnit.MILLISECONDS.sleep(500); // 模拟耗时操作
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                }
                
                // 生成响应
                String result = "Async processed: " + request.data;
                MyResponse response = new MyResponse(200, "OK", result);
                System.out.println("← [AsyncProcessor] Generated response: " + response);
                return response;
            });
        };

        // 4. 构建统一洋葱模型实例
        TinyOnionAsync8<MyRequest, MyResponse> onionModel = new TinyOnionAsync8.Builder<MyRequest, MyResponse>()
                .addSyncInterceptor(loggingSyncInterceptor)      // 外层：日志拦截器
                .addSyncInterceptor(authSyncInterceptor)         // 中层：认证拦截器
                .addSyncInterceptor(dataTransformSyncInterceptor) // 内层：数据转换拦截器
                .processor(asyncProcessor)                 // 异步核心处理器
                .build();

        // 5. 创建请求
        MyRequest request = new MyRequest(
                "https://api.example.com",
                "POST",
                "original data",
                "valid-token-123"
        );

        try {
            System.out.println("\n=== Testing Synchronous Execution ===");
            // 6. 同步执行
            MyResponse syncResponse = onionModel.execute(request).join();
            System.out.println("\nSync execution result: " + syncResponse);
            
            System.out.println("\n=== Testing Asynchronous Execution ===");
            // 7. 异步执行
            CompletableFuture<MyResponse> asyncResponseFuture = onionModel.execute(request);
            System.out.println("Async execution started...");
            
            // 处理异步结果
            asyncResponseFuture.thenAccept(asyncResponse -> {
                System.out.println("\nAsync execution completed:");
                System.out.println("Async execution result: " + asyncResponse);
            });
            
            // 等待异步执行完成（仅用于示例）
            System.out.println("Waiting for async execution to complete...");
            asyncResponseFuture.join();
            
        } catch (Exception e) {
            System.err.println("Error during execution: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
