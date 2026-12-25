package com.sparklink.recruit.service;

import com.sparklink.recruit.config.AppProperties;
import com.sparklink.recruit.domain.ApplicationStatus;
import com.sparklink.recruit.domain.ClubCategory;
import com.sparklink.recruit.domain.Recruitment;
import com.sparklink.recruit.domain.RecruitmentStatus;
import com.sparklink.recruit.domain.Role;
import com.sparklink.recruit.dto.ClubDtos.CategoryView;
import com.sparklink.recruit.dto.ClubDtos.OptionView;
import com.sparklink.recruit.dto.MetaDtos.AiStatus;
import com.sparklink.recruit.dto.MetaDtos.MetaView;
import com.sparklink.recruit.dto.MetaDtos.PlatformStats;
import com.sparklink.recruit.repository.ClubRepository;
import com.sparklink.recruit.repository.RecruitApplicationRepository;
import com.sparklink.recruit.repository.RecruitmentRepository;
import com.sparklink.recruit.repository.UserRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class MetaService {

    private final ClubRepository clubRepository;
    private final RecruitmentRepository recruitmentRepository;
    private final RecruitApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final AppProperties properties;
    private final Clock clock;

    public MetaService(ClubRepository clubRepository, RecruitmentRepository recruitmentRepository,
                       RecruitApplicationRepository applicationRepository, UserRepository userRepository,
                       AppProperties properties, Clock clock) {
        this.clubRepository = clubRepository;
        this.recruitmentRepository = recruitmentRepository;
        this.applicationRepository = applicationRepository;
        this.userRepository = userRepository;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public MetaView getMeta() {
        LocalDate today = LocalDate.now(clock);
        List<Recruitment> all = recruitmentRepository.findAllWithClub();
        long openRecruitments = all.stream().filter(recruitment -> recruitment.isAccepting(today)).count();
        boolean llmReady = StringUtils.hasText(properties.getAi().getApiKey());
        AiStatus ai = llmReady
                ? new AiStatus("LLM_READY", "大模型在线")
                : new AiStatus("FALLBACK_ONLY", "本地知识库兜底");
        PlatformStats stats = new PlatformStats(
                clubRepository.count(),
                openRecruitments,
                userRepository.countByRole(Role.STUDENT),
                applicationRepository.count());
        List<CategoryView> categories = Arrays.stream(ClubCategory.values())
                .map(category -> new CategoryView(category.name(), category.getLabel()))
                .toList();
        List<OptionView> recruitmentStatuses = Arrays.stream(RecruitmentStatus.values())
                .map(status -> new OptionView(status.name(), status.getLabel()))
                .toList();
        List<OptionView> applicationStatuses = Arrays.stream(ApplicationStatus.values())
                .map(status -> new OptionView(status.name(), status.getLabel()))
                .toList();
        return new MetaView(categories, recruitmentStatuses, applicationStatuses, stats, ai);
    }
}
