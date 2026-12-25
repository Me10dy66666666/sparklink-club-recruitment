package com.sparklink.recruit.service;

import com.sparklink.recruit.domain.Club;
import com.sparklink.recruit.domain.ClubCategory;
import com.sparklink.recruit.domain.Recruitment;
import com.sparklink.recruit.domain.RecruitmentStatus;
import com.sparklink.recruit.dto.ClubDtos.ClubDetailView;
import com.sparklink.recruit.dto.ClubDtos.ClubSummaryView;
import com.sparklink.recruit.dto.RecruitmentDtos.RecruitmentView;
import com.sparklink.recruit.exception.ApiException;
import com.sparklink.recruit.repository.ClubRepository;
import com.sparklink.recruit.repository.RecruitmentRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClubService {

    private final ClubRepository clubRepository;
    private final RecruitmentRepository recruitmentRepository;
    private final Clock clock;

    public ClubService(ClubRepository clubRepository, RecruitmentRepository recruitmentRepository, Clock clock) {
        this.clubRepository = clubRepository;
        this.recruitmentRepository = recruitmentRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ClubSummaryView> list(ClubCategory category, String query) {
        LocalDate today = LocalDate.now(clock);
        List<Recruitment> all = recruitmentRepository.findAllWithClub();
        Map<Long, Long> openCounts = new HashMap<>();
        for (Recruitment recruitment : all) {
            if (recruitment.isAccepting(today)) {
                openCounts.merge(recruitment.getClub().getId(), 1L, Long::sum);
            }
        }
        List<String> tokens = SearchTokens.of(query);
        return clubRepository.findAllByOrderByIdAsc().stream()
                .filter(club -> category == null || club.getCategory() == category)
                .filter(club -> matches(club, tokens))
                .map(club -> ViewMapper.toClubSummary(club, openCounts.getOrDefault(club.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public ClubDetailView detail(Long id) {
        Club club = clubRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("CLUB_NOT_FOUND", "没有找到这个社团"));
        LocalDate today = LocalDate.now(clock);
        List<RecruitmentView> recruitments = recruitmentRepository.findByClubIdOrderByDeadlineAsc(club.getId()).stream()
                .filter(recruitment -> recruitment.getStatus() == RecruitmentStatus.OPEN)
                .map(recruitment -> ViewMapper.toRecruitmentView(recruitment, today))
                .toList();
        return ViewMapper.toClubDetail(club, recruitments);
    }

    private boolean matches(Club club, List<String> tokens) {
        if (tokens.isEmpty()) {
            return true;
        }
        String haystack = String.join(" ",
                club.getName(),
                club.getTagline(),
                club.getDescription(),
                club.getTags(),
                club.getCategory().getLabel(),
                club.getMeetingTime(),
                club.getLocation()).toLowerCase(Locale.ROOT);
        return tokens.stream().allMatch(haystack::contains);
    }

    static final class SearchTokens {

        private SearchTokens() {
        }

        static List<String> of(String query) {
            if (query == null || query.isBlank()) {
                return List.of();
            }
            return List.of(query.trim().toLowerCase(Locale.ROOT).split("\\s+"));
        }

        static boolean matchesAll(String haystack, List<String> tokens) {
            return tokens.stream().allMatch(haystack::contains);
        }
    }
}
