package com.sparklink.recruit.dto;

import com.sparklink.recruit.domain.ClubCategory;
import com.sparklink.recruit.domain.RecruitmentStatus;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;

public final class RecruitmentDtos {

    private RecruitmentDtos() {
    }

    public record RecruitmentView(
            Long id,
            Long clubId,
            String clubName,
            String clubBadge,
            String clubAccent,
            ClubCategory clubCategory,
            String categoryLabel,
            String title,
            String description,
            String requirements,
            int quota,
            LocalDate deadline,
            RecruitmentStatus status,
            String statusLabel,
            boolean accepting,
            long daysLeft) {
    }

    public record UpsertRequest(
            @NotBlank(message = "岗位名称不能为空")
            @Size(min = 3, max = 80, message = "岗位名称需为 3-80 个字符")
            String title,
            @NotBlank(message = "岗位介绍不能为空")
            @Size(min = 10, max = 1000, message = "岗位介绍需为 10-1000 个字符")
            String description,
            @NotBlank(message = "招新要求不能为空")
            @Size(min = 5, max = 500, message = "招新要求需为 5-500 个字符")
            String requirements,
            @NotNull(message = "名额不能为空")
            @Min(value = 1, message = "名额至少为 1 人")
            @Max(value = 200, message = "名额不能超过 200 人")
            Integer quota,
            @NotNull(message = "截止日期不能为空")
            @FutureOrPresent(message = "截止日期不能早于今天")
            LocalDate deadline) {
    }

    public record StatusRequest(
            @NotNull(message = "状态不能为空")
            RecruitmentStatus status) {
    }

    public record AdminRecruitmentView(
            Long id,
            String title,
            String description,
            String requirements,
            int quota,
            LocalDate deadline,
            RecruitmentStatus status,
            String statusLabel,
            boolean accepting,
            long daysLeft,
            long applicationCount,
            long pendingCount,
            long interviewCount,
            long acceptedCount,
            long rejectedCount,
            long withdrawnCount,
            Instant createdAt,
            Instant updatedAt) {
    }
}
