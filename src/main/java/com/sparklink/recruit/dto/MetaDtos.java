package com.sparklink.recruit.dto;

import com.sparklink.recruit.dto.ClubDtos.CategoryView;
import com.sparklink.recruit.dto.ClubDtos.OptionView;
import java.util.List;

public final class MetaDtos {

    private MetaDtos() {
    }

    public record PlatformStats(long clubs, long openRecruitments, long students, long applications) {
    }

    public record AiStatus(String mode, String label) {
    }

    public record MetaView(
            List<CategoryView> categories,
            List<OptionView> recruitmentStatuses,
            List<OptionView> applicationStatuses,
            PlatformStats stats,
            AiStatus ai) {
    }
}
