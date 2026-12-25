package com.sparklink.recruit.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.sparklink.recruit.dto.AiDtos.AskResponse;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(properties = {
        "app.ai.api-key=test-secret-key",
        "app.ai.model=mock-model",
        "app.ai.failure-threshold=2",
        "app.ai.read-timeout-seconds=1",
        "app.ai.connect-timeout-seconds=1",
        "app.ai.circuit-open-seconds=60",
        "app.ai.rate-limit-per-minute=100"
})
@ActiveProfiles("test")
class AiLlmIntegrationTest {

    private static final AtomicInteger CALLS = new AtomicInteger();
    private static final AtomicReference<String> LAST_AUTHORIZATION = new AtomicReference<>();
    private static final HttpServer MOCK_SERVER = startMockServer();

    @Autowired
    private AiQaService aiQaService;

    private static HttpServer startMockServer() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/v1/chat/completions", AiLlmIntegrationTest::handleChat);
            server.setExecutor(Executors.newCachedThreadPool(runnable -> {
                Thread thread = new Thread(runnable, "mock-llm");
                thread.setDaemon(true);
                return thread;
            }));
            server.start();
            return server;
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to start mock LLM server", exception);
        }
    }

    private static void handleChat(HttpExchange exchange) throws IOException {
        CALLS.incrementAndGet();
        LAST_AUTHORIZATION.set(exchange.getRequestHeaders().getFirst("Authorization"));
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        if (body.contains("FAIL_TRIGGER")) {
            respond(exchange, 500, "{\"error\":\"mock failure\"}");
            return;
        }
        if (body.contains("SLOW_TRIGGER")) {
            try {
                Thread.sleep(1800L);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }
        String content = "大模型回答：拾光吉他社的春季乐手与主唱招新正在报名，零基础友好，可以在岗位页面提交报名。";
        String payload = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"" + content + "\"}}]}";
        respond(exchange, 200, payload);
    }

    private static void respond(HttpExchange exchange, int status, String payload) throws IOException {
        byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        try {
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(bytes);
            }
        } catch (IOException ignored) {
            // 客户端超时后连接可能已关闭，这里忽略 mock 服务的写回异常。
        }
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("app.ai.base-url", () -> "http://127.0.0.1:" + MOCK_SERVER.getAddress().getPort() + "/v1");
    }

    @AfterAll
    static void stopMockServer() {
        MOCK_SERVER.stop(0);
    }

    @BeforeEach
    void resetState() {
        aiQaService.resetCircuitForTest();
        CALLS.set(0);
        LAST_AUTHORIZATION.set(null);
    }

    private AskResponse ask(String message) {
        return aiQaService.ask(message, "llm-test-" + UUID.randomUUID());
    }

    @Test
    void successfulLlmCallReturnsModelAnswerAndUsesBearerKey() {
        AskResponse response = ask("零基础可以加入吉他社吗？");
        assertThat(response.mode()).isEqualTo("LLM");
        assertThat(response.fallbackReason()).isNull();
        assertThat(response.answer()).contains("大模型回答").contains("拾光吉他社");
        assertThat(response.sources()).isNotEmpty();
        assertThat(CALLS.get()).isEqualTo(1);
        assertThat(LAST_AUTHORIZATION.get()).isEqualTo("Bearer test-secret-key");
    }

    @Test
    void httpFailureFallsBackToKnowledgeBase() {
        AskResponse response = ask("吉他社零基础可以报名吗 FAIL_TRIGGER");
        assertThat(response.mode()).isEqualTo("FALLBACK");
        assertThat(response.fallbackReason()).contains("暂时不可用");
        assertThat(response.answer()).contains("拾光吉他社");
        assertThat(response.sources()).isNotEmpty();
    }

    @Test
    void timeoutFallsBackWithTimeoutReason() {
        AskResponse response = ask("吉他社零基础可以报名吗 SLOW_TRIGGER");
        assertThat(response.mode()).isEqualTo("FALLBACK");
        assertThat(response.fallbackReason()).contains("超时");
        assertThat(response.answer()).contains("拾光吉他社");
    }

    @Test
    void circuitOpensAfterConsecutiveFailuresAndSkipsLlm() {
        ask("吉他社零基础可以报名吗 FAIL_TRIGGER");
        ask("吉他社零基础可以报名吗 FAIL_TRIGGER");
        int callsWhenCircuitOpened = CALLS.get();

        AskResponse third = ask("零基础可以加入吉他社吗？");
        assertThat(third.mode()).isEqualTo("FALLBACK");
        assertThat(third.fallbackReason()).contains("正在恢复中");
        assertThat(third.answer()).contains("拾光吉他社");
        assertThat(CALLS.get()).isEqualTo(callsWhenCircuitOpened);
    }
}
