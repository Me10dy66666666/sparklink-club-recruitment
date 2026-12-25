package com.sparklink.recruit.service;

import com.sparklink.recruit.domain.ApplicationStatus;
import com.sparklink.recruit.domain.Club;
import com.sparklink.recruit.domain.RecruitApplication;
import com.sparklink.recruit.domain.Recruitment;
import com.sparklink.recruit.domain.User;
import com.sparklink.recruit.dto.ApplicationDtos.AdminApplicationView;
import com.sparklink.recruit.dto.ApplicationDtos.ApplicationView;
import com.sparklink.recruit.dto.AuthDtos.UserView;
import com.sparklink.recruit.dto.ClubDtos.ClubDetailView;
import com.sparklink.recruit.dto.ClubDtos.ClubSummaryView;
import com.sparklink.recruit.dto.RecruitmentDtos.AdminRecruitmentView;
import com.sparklink.recruit.dto.RecruitmentDtos.RecruitmentView;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

public final class ViewMapper {

    private ViewMapper() {
    }

    public static UserView toUserView(User user) {
        Club club = user.getClub();
        return new UserView(
                user.getId(),
                user.getUsername(),
                user.getDisplayName(),
                user.getEmail(),
                user.getRole().name(),
                user.getRole().getLabel(),
                club == null ? null : club.getId(),
                club == null ? null : club.getName(),
                club == null ? null : club.getBadge(),
                club == null ? null : club.getAccent());
    }

    public static ClubSummaryView toClubSummary(Club club, long openRecruitmentCount) {
        return new ClubSummaryView(
                club.getId(),
                club.getName(),
                club.getCategory(),
                club.getCategory().getLabel(),
                club.getBadge(),
                club.getAccent(),
                club.getTagline(),
                club.getMeetingTime(),
                club.getLocation(),
                club.tagList(),
                club.getFoundedYear(),
                openRecruitmentCount);
    }

    public static ClubDetailView toClubDetail(Club club, List<RecruitmentView> recruitments) {
        return new ClubDetailView(
                club.getId(),
                club.getName(),
                club.getCategory(),
                club.getCategory().getLabel(),
                club.getBadge(),
                club.getAccent(),
                club.getTagline(),
                club.getDescription(),
                club.getMeetingTime(),
                club.getLocation(),
                club.getContact(),
                club.tagList(),
                club.getFoundedYear(),
                recruitments);
    }

    public static RecruitmentView toRecruitmentView(Recruitment recruitment, LocalDate today) {
        Club club = recruitment.getClub();
        long daysLeft = ChronoUnit.DAYS.between(today, recruitment.getDeadline());
        return new RecruitmentView(
                recruitment.getId(),
                club.getId(),
                club.getName(),
                club.getBadge(),
                club.getAccent(),
                club.getCategory(),
                club.getCategory().getLabel(),
                recruitment.getTitle(),
                recruitment.getDescription(),
                recruitment.getRequirements(),
                recruitment.getQuota(),
                recruitment.getDeadline(),
                recruitment.getStatus(),
                recruitment.getStatus().getLabel(),
                recruitment.isAccepting(today),
                daysLeft);
    }

    public static AdminRecruitmentView toAdminRecruitmentView(Recruitment recruitment, Map<ApplicationStatus, Long> counts,
                                                             LocalDate today) {
        long pending = counts.getOrDefault(ApplicationStatus.PENDING, 0L);
        long interview = counts.getOrDefault(ApplicationStatus.INTERVIEW, 0L);
        long accepted = counts.getOrDefault(ApplicationStatus.ACCEPTED, 0L);
        long rejected = counts.getOrDefault(ApplicationStatus.REJECTED, 0L);
        long withdrawn = counts.getOrDefault(ApplicationStatus.WITHDRAWN, 0L);
        long total = pending + interview + accepted + rejected + withdrawn;
        return new AdminRecruitmentView(
                recruitment.getId(),
                recruitment.getTitle(),
                recruitment.getDescription(),
                recruitment.getRequirements(),
                recruitment.getQuota(),
                recruitment.getDeadline(),
                recruitment.getStatus(),
                recruitment.getStatus().getLabel(),
                recruitment.isAccepting(today),
                ChronoUnit.DAYS.between(today, recruitment.getDeadline()),
                total,
                pending,
                interview,
                accepted,
                rejected,
                withdrawn,
                recruitment.getCreatedAt(),
                recruitment.getUpdatedAt());
    }

    public static ApplicationView toApplicationView(RecruitApplication application, LocalDate today) {
        Recruitment recruitment = application.getRecruitment();
        Club club = recruitment.getClub();
        return new ApplicationView(
                application.getId(),
                recruitment.getId(),
                recruitment.getTitle(),
                club.getId(),
                club.getName(),
                club.getBadge(),
                club.getAccent(),
                recruitment.getDeadline(),
                recruitment.isAccepting(today),
                application.getStatus(),
                application.getStatus().getLabel(),
                application.getPhone(),
                application.getMotivation(),
                application.getExperience(),
                application.getReviewNote(),
                application.getCreatedAt(),
                application.getUpdatedAt());
    }

    public static AdminApplicationView toAdminApplicationView(RecruitApplication application) {
        Recruitment recruitment = application.getRecruitment();
        User applicant = application.getApplicant();
        return new AdminApplicationView(
                application.getId(),
                recruitment.getId(),
                recruitment.getTitle(),
                applicant.getId(),
                applicant.getDisplayName(),
                applicant.getUsername(),
                applicant.getEmail(),
                application.getPhone(),
                application.getMotivation(),
                application.getExperience(),
                application.getStatus(),
                application.getStatus().getLabel(),
                application.getReviewNote(),
                application.getCreatedAt(),
                application.getUpdatedAt());
    }
}
