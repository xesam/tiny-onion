package io.github.xesam.onion;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * TinyOnion2 完整演示示例
 * 覆盖TinyOnion2的所有特性：
 * 1. 同步处理器
 * 2. 异步处理器
 * 3. 多个拦截器
 * 4. 异常处理
 * 5. 上下文传递
 *
 * @author xesam
 */
public class TinyOnionCommonExample {

    public static void main(String[] args) throws Exception {
        System.out.println("=== TinyOnion2 完整演示示例 ===");
        
        // 示例1：同步处理器
        System.out.println("\n1. 同步处理器演示：");
        demoSyncProcessor();
        
        // 示例2：异步处理器
        System.out.println("\n2. 异步处理器演示：");
        demoAsyncProcessor();
        
        // 示例3：多个拦截器
        System.out.println("\n3. 多个拦截器演示：");
        demoMultipleInterceptors();
        
        // 示例4：异常处理
        System.out.println("\n4. 异常处理演示：");
        demoExceptionHandling();
        
        // 示例5：上下文传递
        System.out.println("\n5. 上下文传递演示：");
        demoContext();
        
        System.out.println("\n=== 演示完成 ===");
    }

    /**
     * 演示同步处理器
     */
    private static void demoSyncProcessor() throws Exception {
        // 创建同步处理器
        TinyOnionCommon.Processor<String, String> syncProcessor = (req, next) -> {
            System.out.println("   - 同步处理器执行：" + req);
            next.onSuccess("processed: " + req);
        };
        
        // 创建TinyOnion2实例
        TinyOnionCommon<String, String> onion2 = new TinyOnionCommon.Builder<String, String>()
                .processor(syncProcessor)
                .build();
        
        // 执行请求
        CountDownLatch latch = new CountDownLatch(1);
        
        onion2.execute("sync-request", new TinyOnionCommon.Next<String>() {
            @Override
            public void onSuccess(String result) {
                System.out.println("   ✅ 同步执行成功：" + result);
                latch.countDown();
            }

            @Override
            public void onFailure(Exception e) {
                System.err.println("   ❌ 同步执行失败：" + e.getMessage());
                latch.countDown();
            }
        });
        
        latch.await(2, TimeUnit.SECONDS);
    }

    /**
     * 演示异步处理器
     */
    private static void demoAsyncProcessor() throws Exception {
        // 创建异步处理器
        TinyOnionCommon.Processor<String, String> asyncProcessor = (req, next) -> {
            System.out.println("   - 异步处理器开始执行：" + req);
            
            // 模拟异步操作
            new Thread(() -> {
                try {
                    Thread.sleep(500);
                    System.out.println("   - 异步处理器完成：" + req);
                    next.onSuccess("async-processed: " + req);
                } catch (InterruptedException e) {
                    next.onFailure(e);
                }
            }).start();
        };
        
        // 创建TinyOnion2实例
        TinyOnionCommon<String, String> onion2 = new TinyOnionCommon.Builder<String, String>()
                .processor(asyncProcessor)
                .build();
        
        // 执行请求
        CountDownLatch latch = new CountDownLatch(1);
        
        onion2.execute("async-request", new TinyOnionCommon.Next<String>() {
            @Override
            public void onSuccess(String result) {
                System.out.println("   ✅ 异步执行成功：" + result);
                latch.countDown();
            }

            @Override
            public void onFailure(Exception e) {
                System.err.println("   ❌ 异步执行失败：" + e.getMessage());
                latch.countDown();
            }
        });
        
        System.out.println("   - 异步请求已发送，等待结果...");
        latch.await(2, TimeUnit.SECONDS);
    }

    /**
     * 演示多个拦截器
     */
    private static void demoMultipleInterceptors() throws Exception {
        // 创建处理器
        TinyOnionCommon.Processor<String, String> processor = (req, next) -> {
            System.out.println("   - 核心处理器执行：" + req);
            next.onSuccess("final: " + req);
        };
        
        // 创建日志拦截器
        TinyOnionCommon.Interceptor<String, String> loggingInterceptor = (chain, next) -> {
            String req = chain.request();
            System.out.println("   📝 日志拦截器：收到请求 " + req);
            
            chain.proceed(req, new TinyOnionCommon.Next<String>() {
                @Override
                public void onSuccess(String result) {
                    System.out.println("   📝 日志拦截器：返回响应 " + result);
                    next.onSuccess(result);
                }
                @Override
                public void onFailure(Exception e) {
                    next.onFailure(e);
                }
            });
        };
        
        // 创建超时拦截器
        TinyOnionCommon.Interceptor<String, String> timeoutInterceptor = (chain, next) -> {
            String req = chain.request();
            System.out.println("   ⏱️  超时拦截器：开始计时 " + req);
            long startTime = System.currentTimeMillis();
            
            chain.proceed(req, new TinyOnionCommon.Next<String>() {
                @Override
                public void onSuccess(String result) {
                    long endTime = System.currentTimeMillis();
                    System.out.println("   ⏱️  超时拦截器：耗时 " + (endTime - startTime) + "ms");
                    next.onSuccess(result);
                }
                @Override
                public void onFailure(Exception e) {
                    next.onFailure(e);
                }
            });
        };
        
        // 创建认证拦截器
        TinyOnionCommon.Interceptor<String, String> authInterceptor = (chain, next) -> {
            String req = chain.request();
            System.out.println("   🔐 认证拦截器：验证请求 " + req);
            
            chain.proceed("authenticated-" + req, new TinyOnionCommon.Next<String>() {
                @Override
                public void onSuccess(String result) {
                    System.out.println("   🔐 认证拦截器：请求已认证");
                    next.onSuccess(result);
                }
                @Override
                public void onFailure(Exception e) {
                    next.onFailure(e);
                }
            });
        };
        
        // 创建TinyOnion2实例，添加多个拦截器
        TinyOnionCommon<String, String> onion2 = new TinyOnionCommon.Builder<String, String>()
                .addInterceptor(loggingInterceptor)
                .addInterceptor(authInterceptor)
                .addInterceptor(timeoutInterceptor)
                .processor(processor)
                .build();
        
        // 执行请求
        CountDownLatch latch = new CountDownLatch(1);
        
        onion2.execute("api-request", new TinyOnionCommon.Next<String>() {
            @Override
            public void onSuccess(String result) {
                System.out.println("   ✅ 多个拦截器执行成功：" + result);
                latch.countDown();
            }

            @Override
            public void onFailure(Exception e) {
                System.err.println("   ❌ 多个拦截器执行失败：" + e.getMessage());
                latch.countDown();
            }
        });
        
        latch.await(2, TimeUnit.SECONDS);
    }

    /**
     * 演示异常处理
     */
    private static void demoExceptionHandling() throws Exception {
        // 创建抛出异常的处理器
        TinyOnionCommon.Processor<String, String> exceptionProcessor = (req, next) -> {
            System.out.println("   - 异常处理器：准备抛出异常");
            next.onFailure(new RuntimeException("模拟业务异常"));
        };
        
        // 创建自定义异常处理器
        ExceptionHandler<String, String> customExceptionHandler = (req, context, e) -> {
            System.out.println("   🚨 异常处理器：捕获异常 " + e.getMessage());
            return "handled-error: " + req;
        };
        
        // 创建TinyOnion2实例
        TinyOnionCommon<String, String> onion2 = new TinyOnionCommon.Builder<String, String>()
                .processor(exceptionProcessor)
                .exceptionHandler(customExceptionHandler)
                .build();
        
        // 执行请求
        CountDownLatch latch = new CountDownLatch(1);
        
        onion2.execute("error-request", new TinyOnionCommon.Next<String>() {
            @Override
            public void onSuccess(String result) {
                System.out.println("   ✅ 异常处理成功：" + result);
                latch.countDown();
            }

            @Override
            public void onFailure(Exception e) {
                System.err.println("   ❌ 异常处理失败：" + e.getMessage());
                latch.countDown();
            }
        });
        
        latch.await(2, TimeUnit.SECONDS);
    }

    /**
     * 演示上下文传递
     */
    private static void demoContext() throws Exception {
        // 创建处理器
        TinyOnionCommon.Processor<String, String> processor = (req, next) -> {
            System.out.println("   - 核心处理器执行：" + req);
            // 处理器不需要直接访问上下文，上下文由拦截器链管理
            next.onSuccess("processed: " + req);
        };
        
        // 创建上下文拦截器
        TinyOnionCommon.Interceptor<String, String> contextInterceptor = (chain, next) -> {
            String req = chain.request();
            Context<String> context = chain.context();
            System.out.println("   📋 上下文拦截器：设置上下文信息");
            
            // 在上下文中存储信息
            context.setAttribute("requestId", "req-" + System.currentTimeMillis());
            context.setAttribute("timestamp", System.currentTimeMillis());
            context.setAttribute("userAgent", "TinyOnion2-Example/1.0");
            
            System.out.println("   📋 上下文信息：");
            System.out.println("      - requestId: " + context.getAttribute("requestId"));
            System.out.println("      - timestamp: " + context.getAttribute("timestamp"));
            System.out.println("      - userAgent: " + context.getAttribute("userAgent"));
            
            // 直接传递结果
            chain.proceed(req, next);
        };
        
        // 创建TinyOnion2实例
        TinyOnionCommon<String, String> onion2 = new TinyOnionCommon.Builder<String, String>()
                .addInterceptor(contextInterceptor)
                .processor(processor)
                .build();
        
        // 执行请求
        CountDownLatch latch = new CountDownLatch(1);
        
        onion2.execute("context-request", new TinyOnionCommon.Next<String>() {
            @Override
            public void onSuccess(String result) {
                System.out.println("   ✅ 上下文传递成功：" + result);
                latch.countDown();
            }

            @Override
            public void onFailure(Exception e) {
                System.err.println("   ❌ 上下文传递失败：" + e.getMessage());
                latch.countDown();
            }
        });
        
        latch.await(2, TimeUnit.SECONDS);
    }
}
