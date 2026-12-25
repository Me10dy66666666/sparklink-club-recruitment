package com.sparklink.recruit.dto;

import com.sparklink.recruit.domain.ApplicationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;

public final class ApplicationDtos {

    private ApplicationDtos() {
    }

    public record CreateRequest(
            @NotNull(message = "请选择要报名的岗位")
            Long recruitmentId,
            @NotBlank(message = "手机号不能为空")
            @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入正确的 11 位手机号")
            String phone,
            @NotBlank(message = "报名动机不能为空")
            @Size(min = 10, max = 500, message = "报名动机需为 10-500 个字符")
            String motivation,
            @Size(max = 300, message = "相关经历不能超过 300 个字符")
            String experience) {
    }

    public record ReviewRequest(
            @NotNull(message = "审核结果不能为空")
            ApplicationStatus status,
            @Size(max = 300, message = "审核备注不能超过 300 个字符")
            String note) {
    }

    public record ApplicationView(
            Long id,
            Long recruitmentId,
            String recruitmentTitle,
            Long clubId,
            String clubName,
            String clubBadge,
            String clubAccent,
            LocalDate deadline,
            boolean recruitmentAccepting,
            ApplicationStatus status,
            String statusLabel,
            String phone,
            String motivation,
            String experience,
            String reviewNote,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record AdminApplicationView(
            Long id,
            Long recruitmentId,
            String recruitmentTitle,
            Long applicantId,
            String applicantName,
            String applicantUsername,
            String applicantEmail,
            String phone,
            String motivation,
            String experience,
            ApplicationStatus status,
            String statusLabel,
            String reviewNote,
            Instant createdAt,
            Instant updatedAt) {
    }
}
