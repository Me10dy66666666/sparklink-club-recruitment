package com.sparklink.recruit.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ErrorHandlingTest.BoomController.class)
class ErrorHandlingTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ErrorPageService errorPageService;

    @Test
    void unexpectedApiErrorReturnsJsonWithoutInternalDetails() throws Exception {
        mockMvc.perform(get("/api/test/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("服务器开小差了，请稍后重试"))
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andExpect(content().string(not(containsString("IllegalStateException"))));
    }

    @Test
    void unexpectedPageErrorReturnsUnified500HtmlPage() throws Exception {
        mockMvc.perform(get("/test/boom").accept(MediaType.TEXT_HTML))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("舞台灯光短暂熄了一下")))
                .andExpect(content().string(containsString("追踪编号")));
    }

    @Test
    void errorPageEscapesTraceId() {
        String html = errorPageService.render(HttpStatus.INTERNAL_SERVER_ERROR, "<script>alert(1)</script>");
        assertThat(html).doesNotContain("<script>alert(1)</script>");
        assertThat(html).contains("&lt;script&gt;alert(1)&lt;/script&gt;");
    }

    @RestController
    static class BoomController {

        @GetMapping("/api/test/boom")
        public String apiBoom() {
            throw new IllegalStateException("boom for api test");
        }

        @GetMapping("/test/boom")
        public String pageBoom() {
            throw new IllegalStateException("boom for page test");
        }
    }
}
