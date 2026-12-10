package io.github.xesam.onion;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link SyncOnion} 的单元测试。
 */
class SyncOnionTest {

    @Test
    void testSyncProcessor() throws Exception {
        String request = "test-request";
        String expectedResponse = "processed: " + request;

        SyncOnion<String, String> onion = new SyncOnion.Builder<String, String>()
                .processor(req -> expectedResponse)
                .build();

        String response = onion.execute(request);

        assertEquals(expectedResponse, response);
    }

    @Test
    void testMultipleInterceptorsInOrder() throws Exception {
        String request = "test-request";

        SyncOnion.Processor<String, String> processor = req -> req;

        SyncOnion.Interceptor<String, String> i1 = chain ->
                chain.proceed("interceptor1-" + chain.request());
        SyncOnion.Interceptor<String, String> i2 = chain ->
                chain.proceed("interceptor2-" + chain.request());
        SyncOnion.Interceptor<String, String> i3 = chain ->
                chain.proceed("interceptor3-" + chain.request());

        SyncOnion<String, String> onion = new SyncOnion.Builder<String, String>()
                .addInterceptor(i1)
                .addInterceptor(i2)
                .addInterceptor(i3)
                .processor(processor)
                .build();

        String response = onion.execute(request);

        assertEquals("interceptor3-interceptor2-interceptor1-" + request, response);
    }

    @Test
    void testOnionExecutionOrder() throws Exception {
        String request = "test-request";
        StringBuilder order = new StringBuilder();

        SyncOnion.Processor<String, String> processor = req -> {
            order.append("processor;");
            return "result";
        };

        SyncOnion.Interceptor<String, String> i1 = chain -> {
            order.append("i1-start;");
            String result = chain.proceed(chain.request());
            order.append("i1-end;");
            return result;
        };

        SyncOnion.Interceptor<String, String> i2 = chain -> {
            order.append("i2-start;");
            String result = chain.proceed(chain.request());
            order.append("i2-end;");
            return result;
        };

        SyncOnion<String, String> onion = new SyncOnion.Builder<String, String>()
                .addInterceptor(i1)
                .addInterceptor(i2)
                .processor(processor)
                .build();

        onion.execute(request);

        assertEquals("i1-start;i2-start;processor;i2-end;i1-end;", order.toString());
    }

    @Test
    void testEmptyInterceptors() throws Exception {
        String request = "test-request";
        String expectedResponse = "processed: " + request;

        SyncOnion<String, String> onion = new SyncOnion.Builder<String, String>()
                .processor(req -> expectedResponse)
                .build();

        assertEquals(expectedResponse, onion.execute(request));
    }

    @Test
    void testExceptionPropagatesToExceptionHandler() {
        String request = "test-request";
        String originalMessage = "processor boom";

        SyncOnion<String, String> onion = new SyncOnion.Builder<String, String>()
                .processor(req -> {
                    throw new IllegalStateException(originalMessage);
                })
                .build();

        RuntimeException thrown = assertThrows(RuntimeException.class, () -> onion.execute(request));

        assertEquals(originalMessage, thrown.getMessage());
    }

    @Test
    void testExceptionHandlerReturnsFallbackResponse() {
        String request = "test-request";

        ExceptionHandler<String, String> handler = (req, ctx, e) -> "fallback:" + e.getMessage();

        SyncOnion<String, String> onion = new SyncOnion.Builder<String, String>()
                .processor(req -> {
                    throw new IllegalStateException("boom");
                })
                .exceptionHandler(handler)
                .build();

        assertEquals("fallback:boom", onion.execute(request));
    }

    @Test
    void testContextSharedAcrossChain() throws Exception {
        String request = "test-request";

        SyncOnion.Processor<String, String> processor = req -> "done";

        SyncOnion.Interceptor<String, String> writer = chain -> {
            chain.context().setAttribute("key", "value");
            return chain.proceed(chain.request());
        };

        SyncOnion.Interceptor<String, String> reader = chain -> {
            assertEquals("value", chain.context().getAttribute("key"),
                    "下游拦截器应能看到上游写入的 context 属性");
            return chain.proceed(chain.request());
        };

        SyncOnion<String, String> onion = new SyncOnion.Builder<String, String>()
                .addInterceptor(writer)
                .addInterceptor(reader)
                .processor(processor)
                .build();

        assertEquals("done", onion.execute(request));
    }

    @Test
    void testRequestRewriteViaProceed() throws Exception {
        String request = "hello";

        SyncOnion.Processor<String, String> processor = req -> "processed:" + req;

        SyncOnion.Interceptor<String, String> rewriter = chain ->
                chain.proceed("rewritten");

        SyncOnion<String, String> onion = new SyncOnion.Builder<String, String>()
                .addInterceptor(rewriter)
                .processor(processor)
                .build();

        assertEquals("processed:rewritten", onion.execute(request));
    }

    @Test
    void testInstanceIsReusableAndThreadSafe() throws Exception {
        SyncOnion<String, String> onion = new SyncOnion.Builder<String, String>()
                .processor(req -> "p:" + req)
                .build();

        int threads = 32;
        List<Thread> threadList = new ArrayList<>();
        List<AssertionError> errors = Collections.synchronizedList(new ArrayList<>());

        for (int i = 0; i < threads; i++) {
            final int id = i;
            Thread t = new Thread(() -> {
                try {
                    String resp = onion.execute("req-" + id);
                    if (!("p:req-" + id).equals(resp)) {
                        errors.add(new AssertionError("wrong resp: " + resp));
                    }
                } catch (AssertionError e) {
                    errors.add(e);
                }
            });
            threadList.add(t);
            t.start();
        }

        for (Thread t : threadList) {
            t.join();
        }

        assertTrue(errors.isEmpty(), "并发执行不应产生错误: " + errors);
    }

    @Test
    void testBuilderValidatesProcessorNotNull() {
        assertThrows(IllegalArgumentException.class,
                () -> new SyncOnion.Builder<String, String>().build());
    }

    @Test
    void testBuilderValidatesInterceptorNotNull() {
        assertThrows(IllegalArgumentException.class,
                () -> new SyncOnion.Builder<String, String>().addInterceptor(null));
    }
}
