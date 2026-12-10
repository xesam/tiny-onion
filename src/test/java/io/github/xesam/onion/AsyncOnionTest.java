package io.github.xesam.onion;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link AsyncOnion} 的单元测试。
 */
class AsyncOnionTest {

    @Test
    void testAsyncProcessor() {
        String request = "test-request";
        String expectedResponse = "processed: " + request;

        AsyncOnion<String, String> onion = new AsyncOnion.Builder<String, String>()
                .processor(req -> CompletableFuture.completedFuture(expectedResponse))
                .build();

        assertEquals(expectedResponse, onion.execute(request).join());
    }

    @Test
    void testMultipleInterceptorsInOrder() {
        String request = "test-request";

        AsyncOnion.Processor<String, String> processor = req ->
                CompletableFuture.completedFuture(req);

        AsyncOnion.Interceptor<String, String> i1 = chain ->
                chain.proceed("interceptor1-" + chain.request());
        AsyncOnion.Interceptor<String, String> i2 = chain ->
                chain.proceed("interceptor2-" + chain.request());
        AsyncOnion.Interceptor<String, String> i3 = chain ->
                chain.proceed("interceptor3-" + chain.request());

        AsyncOnion<String, String> onion = new AsyncOnion.Builder<String, String>()
                .addInterceptor(i1)
                .addInterceptor(i2)
                .addInterceptor(i3)
                .processor(processor)
                .build();

        assertEquals("interceptor3-interceptor2-interceptor1-" + request,
                onion.execute(request).join());
    }

    @Test
    void testOnionExecutionOrder() {
        String request = "test-request";
        StringBuilder order = new StringBuilder();

        AsyncOnion.Processor<String, String> processor = req -> {
            order.append("processor;");
            return CompletableFuture.completedFuture("result");
        };

        AsyncOnion.Interceptor<String, String> i1 = chain -> {
            order.append("i1-start;");
            return chain.proceed(chain.request()).thenApply(result -> {
                order.append("i1-end;");
                return result;
            });
        };

        AsyncOnion.Interceptor<String, String> i2 = chain -> {
            order.append("i2-start;");
            return chain.proceed(chain.request()).thenApply(result -> {
                order.append("i2-end;");
                return result;
            });
        };

        AsyncOnion<String, String> onion = new AsyncOnion.Builder<String, String>()
                .addInterceptor(i1)
                .addInterceptor(i2)
                .processor(processor)
                .build();

        onion.execute(request).join();

        assertEquals("i1-start;i2-start;processor;i2-end;i1-end;", order.toString());
    }

    @Test
    void testTrueAsyncExecution() throws Exception {
        String request = "test-request";
        String expectedResponse = "async-result";

        // 处理器真正异步执行（在另一个线程完成）
        AsyncOnion.Processor<String, String> processor = req ->
                CompletableFuture.supplyAsync(() -> {
                    try {
                        TimeUnit.MILLISECONDS.sleep(100);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    return expectedResponse;
                });

        AsyncOnion<String, String> onion = new AsyncOnion.Builder<String, String>()
                .processor(processor)
                .build();

        // 用 latch 验证 execute 不会阻塞调用线程
        CountDownLatch executed = new CountDownLatch(1);
        CompletableFuture<String> future = onion.execute(request);
        future.whenComplete((r, e) -> executed.countDown());

        assertTrue(executed.await(2, TimeUnit.SECONDS), "异步结果应在超时前完成");
        assertEquals(expectedResponse, future.join());
    }

    @Test
    void testShortCircuit() {
        String request = "test-request";

        AtomicInteger processorCalls = new AtomicInteger(0);

        AsyncOnion.Processor<String, String> processor = req -> {
            processorCalls.incrementAndGet();
            return CompletableFuture.completedFuture("downstream");
        };

        // 拦截器直接短路，不调用 proceed
        AsyncOnion.Interceptor<String, String> shortCircuit = chain ->
                CompletableFuture.completedFuture("short-circuited");

        AsyncOnion<String, String> onion = new AsyncOnion.Builder<String, String>()
                .addInterceptor(shortCircuit)
                .processor(processor)
                .build();

        assertEquals("short-circuited", onion.execute(request).join());
        assertEquals(0, processorCalls.get(), "短路后核心处理器不应被调用");
    }

    @Test
    void testExceptionPropagatesToExceptionHandler() {
        String request = "test-request";
        String originalMessage = "processor boom";

        AsyncOnion<String, String> onion = new AsyncOnion.Builder<String, String>()
                .processor(req -> {
                    CompletableFuture<String> f = new CompletableFuture<>();
                    f.completeExceptionally(new IllegalStateException(originalMessage));
                    return f;
                })
                .build();

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> onion.execute(request).join());

        // join 会抛 CompletionException，其 cause 应为原始业务异常
        assertInstanceOf(java.util.concurrent.CompletionException.class, thrown);
        assertEquals(originalMessage, thrown.getCause().getMessage());
    }

    @Test
    void testExceptionHandlerReturnsFallbackResponse() {
        String request = "test-request";

        ExceptionHandler<String, String> handler = (req, ctx, e) -> "fallback:" + e.getMessage();

        AsyncOnion<String, String> onion = new AsyncOnion.Builder<String, String>()
                .processor(req -> {
                    CompletableFuture<String> f = new CompletableFuture<>();
                    f.completeExceptionally(new IllegalStateException("boom"));
                    return f;
                })
                .exceptionHandler(handler)
                .build();

        assertEquals("fallback:boom", onion.execute(request).join());
    }

    @Test
    void testContextSharedAcrossChain() {
        String request = "test-request";

        AsyncOnion.Processor<String, String> processor = req ->
                CompletableFuture.completedFuture("done");

        AsyncOnion.Interceptor<String, String> writer = chain -> {
            chain.context().setAttribute("key", "value");
            return chain.proceed(chain.request());
        };

        AsyncOnion.Interceptor<String, String> reader = chain -> {
            assertEquals("value", chain.context().getAttribute("key"),
                    "下游拦截器应能看到上游写入的 context 属性");
            return chain.proceed(chain.request());
        };

        AsyncOnion<String, String> onion = new AsyncOnion.Builder<String, String>()
                .addInterceptor(writer)
                .addInterceptor(reader)
                .processor(processor)
                .build();

        assertEquals("done", onion.execute(request).join());
    }

    @Test
    void testRequestRewriteViaProceed() {
        String request = "hello";

        AsyncOnion.Processor<String, String> processor = req ->
                CompletableFuture.completedFuture("processed:" + req);

        AsyncOnion.Interceptor<String, String> rewriter = chain ->
                chain.proceed("rewritten");

        AsyncOnion<String, String> onion = new AsyncOnion.Builder<String, String>()
                .addInterceptor(rewriter)
                .processor(processor)
                .build();

        assertEquals("processed:rewritten", onion.execute(request).join());
    }

    @Test
    void testInstanceIsReusableAndThreadSafe() throws Exception {
        AtomicInteger counter = new AtomicInteger(0);

        AsyncOnion<String, String> onion = new AsyncOnion.Builder<String, String>()
                .addInterceptor(chain -> {
                    chain.context().setAttribute("id", counter.incrementAndGet());
                    return chain.proceed(chain.request());
                })
                .processor(req -> CompletableFuture.completedFuture("p:" + req))
                .build();

        int threads = 32;
        List<Thread> threadList = new ArrayList<>();
        List<AssertionError> errors = Collections.synchronizedList(new ArrayList<>());

        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);

        for (int i = 0; i < threads; i++) {
            final int id = i;
            Thread t = new Thread(() -> {
                ready.countDown();
                try {
                    start.await();
                    String resp = onion.execute("req-" + id).join();
                    if (!("p:req-" + id).equals(resp)) {
                        errors.add(new AssertionError("wrong resp: " + resp));
                    }
                } catch (Exception e) {
                    errors.add(new AssertionError("unexpected exception: " + e));
                }
            });
            threadList.add(t);
            t.start();
        }

        ready.await();
        start.countDown();

        for (Thread t : threadList) {
            t.join();
        }

        assertTrue(errors.isEmpty(), "并发执行不应产生错误: " + errors);
    }

    @Test
    void testInterceptorReturningNullIsRejected() {
        String request = "test-request";

        AsyncOnion<String, String> onion = new AsyncOnion.Builder<String, String>()
                .addInterceptor(chain -> null)
                .processor(req -> CompletableFuture.completedFuture("downstream"))
                .build();

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> onion.execute(request).join());

        assertTrue(thrown.getCause() instanceof NullPointerException,
                "拦截器返回 null 应拆发 NullPointerException，实际: " + thrown.getCause());
    }

    @Test
    void testBuilderValidatesProcessorNotNull() {
        assertThrows(IllegalArgumentException.class,
                () -> new AsyncOnion.Builder<String, String>().build());
    }

    @Test
    void testBuilderValidatesInterceptorNotNull() {
        assertThrows(IllegalArgumentException.class,
                () -> new AsyncOnion.Builder<String, String>().addInterceptor(null));
    }
}
