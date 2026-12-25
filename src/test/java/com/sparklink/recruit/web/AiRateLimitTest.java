package com.sparklink.recruit.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = {"app.ai.rate-limit-per-minute=2", "app.ai.api-key="})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AiRateLimitTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void thirdQuestionWithinAMinuteReturns429() throws Exception {
        MockHttpSession session = new MockHttpSession();
        MvcResult csrfResult = mockMvc.perform(get("/api/auth/csrf").session(session))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode csrfBody = objectMapper.readTree(csrfResult.getResponse().getContentAsString());
        String token = csrfBody.get("token").asText();
        Cookie cookie = new Cookie("XSRF-TOKEN", token);

        for (int i = 0; i < 2; i++) {
            mockMvc.perform(post("/api/ai/ask")
                            .session(session)
                            .cookie(cookie)
                            .header("X-XSRF-TOKEN", token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"message\":\"最近哪些招新快截止了\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.mode").value("FALLBACK"));
        }

        mockMvc.perform(post("/api/ai/ask")
                        .session(session)
                        .cookie(cookie)
                        .header("X-XSRF-TOKEN", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"最近哪些招新快截止了\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("RATE_LIMITED"));
    }
}
