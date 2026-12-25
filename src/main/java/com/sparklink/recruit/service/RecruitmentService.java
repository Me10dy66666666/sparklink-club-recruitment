package com.sparklink.recruit.service;

import com.sparklink.recruit.domain.ClubCategory;
import com.sparklink.recruit.domain.Recruitment;
import com.sparklink.recruit.domain.RecruitmentStatus;
import com.sparklink.recruit.dto.RecruitmentDtos.RecruitmentView;
import com.sparklink.recruit.exception.ApiException;
import com.sparklink.recruit.repository.RecruitmentRepository;
import com.sparklink.recruit.service.ClubService.SearchTokens;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecruitmentService {

    private final RecruitmentRepository recruitmentRepository;
    private final Clock clock;

    public RecruitmentService(RecruitmentRepository recruitmentRepository, Clock clock) {
        this.recruitmentRepository = recruitmentRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<RecruitmentView> listPublic(ClubCategory category, String query, RecruitmentStatus status) {
        LocalDate today = LocalDate.now(clock);
        List<String> tokens = SearchTokens.of(query);
        return recruitmentRepository.findByStatusOrderByDeadlineAsc(status).stream()
                .filter(recruitment -> category == null || recruitment.getClub().getCategory() == category)
                .filter(recruitment -> matches(recruitment, tokens))
                .map(recruitment -> ViewMapper.toRecruitmentView(recruitment, today))
                .toList();
    }

    @Transactional(readOnly = true)
    public RecruitmentView getPublic(Long id) {
        Recruitment recruitment = recruitmentRepository.findWithClubById(id)
                .orElseThrow(() -> ApiException.notFound("RECRUITMENT_NOT_FOUND", "没有找到这个招新岗位"));
        return ViewMapper.toRecruitmentView(recruitment, LocalDate.now(clock));
    }

    private boolean matches(Recruitment recruitment, List<String> tokens) {
        if (tokens.isEmpty()) {
            return true;
        }
        String haystack = String.join(" ",
                recruitment.getTitle(),
                recruitment.getDescription(),
                recruitment.getRequirements(),
                recruitment.getClub().getName(),
                recruitment.getClub().getCategory().getLabel()).toLowerCase(Locale.ROOT);
        return SearchTokens.matchesAll(haystack, tokens);
    }
}
