package io.github.xesam.onion;

/**
 * TinyOnion0 性能对比示例
 * 比较原始版本和优化版本的性能差异
 *
 * @author xesam
 */
public class TinyOnionPerformanceExample {

    public static void main(String[] args) throws Exception {
        System.out.println("=== TinyOnion0 性能对比示例 ===");
        
        // 配置测试参数
        int iterations = 100000;
        int interceptorsCount = 5;
        
        // 创建处理器
        SyncOnionBase.Processor<String, String> processor = req -> {
            return "result-" + req;
        };
        
        // 创建多个拦截器
        SyncOnionBase.Interceptor<String, String>[] interceptors = new SyncOnionBase.Interceptor[interceptorsCount];
        for (int i = 0; i < interceptorsCount; i++) {
            final int index = i;
            interceptors[i] = chain -> {
                String req = chain.request();
                String modifiedReq = "interceptor-" + index + "-" + req;
                return chain.proceed(modifiedReq);
            };
        }
        
        // 构建TinyOnion0实例
        TinyOnionCompat.Builder<String, String> onion0Builder = new TinyOnionCompat.Builder<>();
        for (SyncOnionBase.Interceptor<String, String> interceptor : interceptors) {
            onion0Builder.addInterceptor(interceptor);
        }
        TinyOnionCompat<String, String> onion0 = onion0Builder.processor(processor).build();
        
        // 构建TinyOnion0B实例
        TinyOnion.Builder<String, String> onion0BBuilder = new TinyOnion.Builder<>();
        for (SyncOnionBase.Interceptor<String, String> interceptor : interceptors) {
            onion0BBuilder.addInterceptor(interceptor);
        }
        TinyOnion<String, String> onion0B = onion0BBuilder.processor(processor).build();
        
        System.out.println("测试配置：");
        System.out.println("   迭代次数: " + iterations);
        System.out.println("   拦截器数量: " + interceptorsCount);
        
        // 预热
        System.out.println("\n预热中...");
        for (int i = 0; i < 10000; i++) {
            onion0.execute("warmup");
            onion0B.execute("warmup");
        }
        
        // 测试TinyOnion0
        System.out.println("\n测试TinyOnion0（原始版本）...");
        long startTime0 = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            onion0.execute("test-" + i);
        }
        long endTime0 = System.nanoTime();
        long duration0 = endTime0 - startTime0;
        
        // 测试TinyOnion0B
        System.out.println("测试TinyOnion0B（优化版本）...");
        long startTime1 = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            onion0B.execute("test-" + i);
        }
        long endTime1 = System.nanoTime();
        long duration1 = endTime1 - startTime1;
        
        // 计算结果
        double avgTime0 = duration0 / (double) iterations;
        double avgTime1 = duration1 / (double) iterations;
        double improvement = (avgTime0 - avgTime1) / avgTime0 * 100;
        
        // 输出结果
        System.out.println("\n性能测试结果：");
        System.out.println("   TinyOnion0（原始版本）:");
        System.out.println("      总耗时: " + (duration0 / 1000000) + " ms");
        System.out.println("      平均每次耗时: " + avgTime0 + " ns");
        
        System.out.println("   TinyOnion0B（优化版本）:");
        System.out.println("      总耗时: " + (duration1 / 1000000) + " ms");
        System.out.println("      平均每次耗时: " + avgTime1 + " ns");
        
        System.out.println("   性能提升: " + String.format("%.2f", improvement) + "%");
        
        System.out.println("\n=== 性能测试完成 ===");
    }
}