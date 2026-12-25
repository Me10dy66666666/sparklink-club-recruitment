package com.sparklink.recruit.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.sparklink.recruit.dto.AiDtos.AskResponse;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class AiQaServiceTest {

    @Autowired
    private AiQaService aiQaService;

    @BeforeEach
    void resetCircuit() {
        aiQaService.resetCircuitForTest();
    }

    private AskResponse ask(String message) {
        return aiQaService.ask(message, "test-" + UUID.randomUUID());
    }

    @Test
    void greetingAnswersWithoutSources() {
        AskResponse response = ask("你好");
        assertThat(response.mode()).isEqualTo("FALLBACK");
        assertThat(response.fallbackReason()).contains("未配置大模型");
        assertThat(response.answer()).contains("小助手");
        assertThat(response.sources()).isEmpty();
        assertThat(response.suggestions()).isNotEmpty();
    }

    @Test
    void zeroBasisQuestionUsesRealRequirementsAndCitesGuitarClub() {
        AskResponse response = ask("零基础可以加入吉他社吗？");
        assertThat(response.mode()).isEqualTo("FALLBACK");
        assertThat(response.answer()).contains("拾光吉他社").contains("无需任何基础");
        assertThat(response.sources()).anyMatch(source -> source.label().contains("拾光吉他社"));
        assertThat(response.latencyMs()).isGreaterThanOrEqualTo(0);
    }

    @Test
    void deadlineQuestionOnlyListsAcceptingRecruitments() {
        AskResponse response = ask("最近哪些招新快截止了？");
        assertThat(response.answer()).contains("截止").contains("秋季捕光计划");
        assertThat(response.answer()).doesNotContain("寒假吉他打卡营");
        assertThat(response.sources()).isNotEmpty();
    }

    @Test
    void applyQuestionExplainsFullFlow() {
        AskResponse response = ask("怎么报名呀？");
        assertThat(response.answer()).contains("注册并登录").contains("立即报名").contains("我的报名");
        assertThat(response.sources()).isNotEmpty();
    }

    @Test
    void processQuestionExplainsReviewAndWithdraw() {
        AskResponse response = ask("报名后怎么看审核进度，可以撤回吗？");
        assertThat(response.answer()).contains("待审核").contains("撤回").contains("我的报名");
    }

    @Test
    void categoryQuestionFindsTechClub() {
        AskResponse response = ask("有什么科技创新类社团？");
        assertThat(response.answer()).contains("代码星图工作室");
        assertThat(response.sources()).anyMatch(source -> source.label().contains("代码星图"));
    }

    @Test
    void recommendationQuestionFindsPhotographyClub() {
        AskResponse response = ask("我想学摄影，有什么推荐吗？");
        assertThat(response.answer()).contains("显影摄影社");
        assertThat(response.sources()).anyMatch(source -> source.label().contains("显影摄影社"));
    }

    @Test
    void unrelatedQuestionFallsBackToNearestOpenRecruitments() {
        AskResponse response = ask("食堂今天午饭吃什么？");
        assertThat(response.answer()).contains("没有找到完全匹配");
        assertThat(response.sources()).isNotEmpty();
        assertThat(response.mode()).isEqualTo("FALLBACK");
    }
}
