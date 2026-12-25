package com.sparklink.recruit.dto;

import com.sparklink.recruit.domain.ClubCategory;
import java.util.List;

public final class ClubDtos {

    private ClubDtos() {
    }

    public record CategoryView(String value, String label) {
    }

    public record OptionView(String value, String label) {
    }

    public record ClubSummaryView(
            Long id,
            String name,
            ClubCategory category,
            String categoryLabel,
            String badge,
            String accent,
            String tagline,
            String meetingTime,
            String location,
            List<String> tags,
            int foundedYear,
            long openRecruitmentCount) {
    }

    public record ClubDetailView(
            Long id,
            String name,
            ClubCategory category,
            String categoryLabel,
            String badge,
            String accent,
            String tagline,
            String description,
            String meetingTime,
            String location,
            String contact,
            List<String> tags,
            int foundedYear,
            List<RecruitmentDtos.RecruitmentView> recruitments) {
    }
}
