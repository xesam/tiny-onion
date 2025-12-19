package io.github.xesam.onion;

/**
 * TinyOnion0 使用示例
 * 展示最简单的洋葱模型使用方法
 *
 * @author xesam
 */
public class TinyOnionCompatExample {

    public static void main(String[] args) throws Exception {
        System.out.println("=== TinyOnion0 简单示例 ===");
        
        // 1. 创建同步处理器
        SyncOnionBase.Processor<String, String> processor = req -> {
            System.out.println("   处理器: 处理请求 " + req);
            return "处理结果: " + req;
        };
        
        // 2. 创建拦截器
        SyncOnionBase.Interceptor<String, String> loggingInterceptor = chain -> {
            String req = chain.request();
            System.out.println("   拦截器1: 开始处理 " + req);
            String result = chain.proceed(req);
            System.out.println("   拦截器1: 处理完成 " + result);
            return result;
        };
        
        SyncOnionBase.Interceptor<String, String> modifyingInterceptor = chain -> {
            String req = chain.request();
            System.out.println("   拦截器2: 收到请求 " + req);
            // 修改请求
            String modifiedReq = "修改后的-" + req;
            System.out.println("   拦截器2: 修改请求为 " + modifiedReq);
            String result = chain.proceed(modifiedReq);
            // 修改响应
            String modifiedResult = "增强的-" + result;
            System.out.println("   拦截器2: 修改响应为 " + modifiedResult);
            return modifiedResult;
        };
        
        // 3. 构建TinyOnion0实例
        TinyOnionCompat<String, String> onion0 = new TinyOnionCompat.Builder<String, String>()
                .addInterceptor(loggingInterceptor)
                .addInterceptor(modifyingInterceptor)
                .processor(processor)
                .build();
        
        // 4. 执行请求
        System.out.println("\n1. 执行请求: 'hello'");
        String response = onion0.execute("hello");
        
        // 5. 输出结果
        System.out.println("\n2. 最终结果: " + response);
        
        System.out.println("\n=== 示例结束 ===");
    }
}