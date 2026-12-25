package com.sparklink.recruit.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class RecruitmentTest {

    private Recruitment recruitment(LocalDate deadline, RecruitmentStatus status) {
        Club club = new Club("测试社团", ClubCategory.TECH, "测", "#000000", "口号", "简介", "每周", "线上", "群",
                "测试", 2020, Instant.now());
        return new Recruitment(club, "测试岗位", "岗位介绍足够长用于测试", "岗位要求", 10, deadline, status, Instant.now());
    }

    @Test
    void openRecruitmentBeforeDeadlineIsAccepting() {
        assertThat(recruitment(LocalDate.of(2027, 1, 10), RecruitmentStatus.OPEN)
                .isAccepting(LocalDate.of(2027, 1, 1))).isTrue();
    }

    @Test
    void openRecruitmentOnDeadlineDayIsStillAccepting() {
        assertThat(recruitment(LocalDate.of(2027, 1, 10), RecruitmentStatus.OPEN)
                .isAccepting(LocalDate.of(2027, 1, 10))).isTrue();
    }

    @Test
    void openRecruitmentAfterDeadlineMustNotAcceptApplications() {
        assertThat(recruitment(LocalDate.of(2027, 1, 10), RecruitmentStatus.OPEN)
                .isAccepting(LocalDate.of(2027, 1, 11))).isFalse();
    }

    @Test
    void closedRecruitmentIsNeverAccepting() {
        assertThat(recruitment(LocalDate.of(2027, 1, 10), RecruitmentStatus.CLOSED)
                .isAccepting(LocalDate.of(2027, 1, 1))).isFalse();
    }
}
