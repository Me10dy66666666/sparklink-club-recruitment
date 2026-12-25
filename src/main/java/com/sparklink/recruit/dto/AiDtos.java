package com.sparklink.recruit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public final class AiDtos {

    private AiDtos() {
    }

    public record AskRequest(
            @NotBlank(message = "问题不能为空")
            @Size(min = 2, max = 300, message = "问题需为 2-300 个字符")
            String message) {
    }

    public record SourceRef(String type, Long clubId, Long recruitmentId, String label) {
    }

    public record AskResponse(
            String answer,
            String mode,
            String fallbackReason,
            List<SourceRef> sources,
            List<String> suggestions,
            long latencyMs) {
    }
}
