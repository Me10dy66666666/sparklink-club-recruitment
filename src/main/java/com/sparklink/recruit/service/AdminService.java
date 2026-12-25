package com.sparklink.recruit.service;

import com.sparklink.recruit.domain.ApplicationStatus;
import com.sparklink.recruit.domain.RecruitApplication;
import com.sparklink.recruit.domain.Recruitment;
import com.sparklink.recruit.domain.RecruitmentStatus;
import com.sparklink.recruit.domain.Role;
import com.sparklink.recruit.domain.User;
import com.sparklink.recruit.dto.ApplicationDtos.AdminApplicationView;
import com.sparklink.recruit.dto.ApplicationDtos.ReviewRequest;
import com.sparklink.recruit.dto.RecruitmentDtos.AdminRecruitmentView;
import com.sparklink.recruit.dto.RecruitmentDtos.StatusRequest;
import com.sparklink.recruit.dto.RecruitmentDtos.UpsertRequest;
import com.sparklink.recruit.exception.ApiException;
import com.sparklink.recruit.repository.RecruitApplicationRepository;
import com.sparklink.recruit.repository.RecruitmentRepository;
import com.sparklink.recruit.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final RecruitmentRepository recruitmentRepository;
    private final RecruitApplicationRepository applicationRepository;
    private final Clock clock;

    public AdminService(UserRepository userRepository, RecruitmentRepository recruitmentRepository,
                        RecruitApplicationRepository applicationRepository, Clock clock) {
        this.userRepository = userRepository;
        this.recruitmentRepository = recruitmentRepository;
        this.applicationRepository = applicationRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<AdminRecruitmentView> listRecruitments(String username) {
        User admin = requireAdmin(username);
        List<Recruitment> recruitments = recruitmentRepository.findByClubIdOrderByDeadlineAsc(admin.getClub().getId());
        Map<Long, Map<ApplicationStatus, Long>> counts = loadCounts(recruitments.stream().map(Recruitment::getId).toList());
        LocalDate today = LocalDate.now(clock);
        return recruitments.stream()
                .map(recruitment -> ViewMapper.toAdminRecruitmentView(recruitment,
                        counts.getOrDefault(recruitment.getId(), Map.of()), today))
                .toList();
    }

    @Transactional
    public AdminRecruitmentView createRecruitment(String username, UpsertRequest request) {
        User admin = requireAdmin(username);
        Instant now = Instant.now(clock);
        Recruitment recruitment = new Recruitment(
                admin.getClub(),
                request.title().trim(),
                request.description().trim(),
                request.requirements().trim(),
                request.quota(),
                request.deadline(),
                RecruitmentStatus.OPEN,
                now);
        Recruitment saved = recruitmentRepository.save(recruitment);
        return ViewMapper.toAdminRecruitmentView(saved, Map.of(), LocalDate.now(clock));
    }

    @Transactional
    public AdminRecruitmentView updateRecruitment(String username, Long id, UpsertRequest request) {
        User admin = requireAdmin(username);
        Recruitment recruitment = loadOwnedRecruitment(admin, id);
        long accepted = applicationRepository.countByRecruitmentIdAndStatus(id, ApplicationStatus.ACCEPTED);
        if (request.quota() < accepted) {
            throw ApiException.conflict("QUOTA_BELOW_ACCEPTED", "名额不能少于已录取人数（当前已录取 " + accepted + " 人）");
        }
        recruitment.updateDetails(
                request.title().trim(),
                request.description().trim(),
                request.requirements().trim(),
                request.quota(),
                request.deadline(),
                Instant.now(clock));
        Recruitment saved = recruitmentRepository.save(recruitment);
        Map<ApplicationStatus, Long> counts = loadCounts(List.of(id)).getOrDefault(id, Map.of());
        return ViewMapper.toAdminRecruitmentView(saved, counts, LocalDate.now(clock));
    }

    @Transactional
    public AdminRecruitmentView changeRecruitmentStatus(String username, Long id, StatusRequest request) {
        User admin = requireAdmin(username);
        Recruitment recruitment = loadOwnedRecruitment(admin, id);
        recruitment.changeStatus(request.status(), Instant.now(clock));
        Recruitment saved = recruitmentRepository.save(recruitment);
        Map<ApplicationStatus, Long> counts = loadCounts(List.of(id)).getOrDefault(id, Map.of());
        return ViewMapper.toAdminRecruitmentView(saved, counts, LocalDate.now(clock));
    }

    @Transactional
    public void deleteRecruitment(String username, Long id) {
        User admin = requireAdmin(username);
        Recruitment recruitment = loadOwnedRecruitment(admin, id);
        if (applicationRepository.existsByRecruitmentId(id)) {
            throw ApiException.conflict("RECRUITMENT_HAS_APPLICATIONS", "该岗位已经收到报名，无法删除，可以选择关闭岗位");
        }
        recruitmentRepository.delete(recruitment);
    }

    @Transactional(readOnly = true)
    public List<AdminApplicationView> listApplications(String username, Long recruitmentId, ApplicationStatus status) {
        User admin = requireAdmin(username);
        return applicationRepository.findAllForClub(admin.getClub().getId()).stream()
                .filter(application -> recruitmentId == null || application.getRecruitment().getId().equals(recruitmentId))
                .filter(application -> status == null || application.getStatus() == status)
                .map(ViewMapper::toAdminApplicationView)
                .toList();
    }

    @Transactional
    public AdminApplicationView review(String username, Long applicationId, ReviewRequest request) {
        User admin = requireAdmin(username);
        RecruitApplication application = applicationRepository.findDetailById(applicationId)
                .orElseThrow(() -> ApiException.notFound("APPLICATION_NOT_FOUND", "没有找到这条报名记录"));
        if (!application.getRecruitment().getClub().getId().equals(admin.getClub().getId())) {
            throw ApiException.forbidden("无权审核其他社团的报名");
        }
        Long recruitmentId = application.getRecruitment().getId();
        Recruitment recruitment = recruitmentRepository.findByIdForUpdate(recruitmentId)
                .orElseThrow(() -> ApiException.notFound("RECRUITMENT_NOT_FOUND", "岗位不存在"));

        ApplicationStatus target = request.status();
        if (target != ApplicationStatus.INTERVIEW && target != ApplicationStatus.ACCEPTED
                && target != ApplicationStatus.REJECTED) {
            throw ApiException.badRequest("INVALID_REVIEW_STATUS", "审核结果只能为面试、录取或未通过");
        }
        ApplicationStatus current = application.getStatus();
        boolean allowed = current == ApplicationStatus.PENDING
                || (current == ApplicationStatus.INTERVIEW && target != ApplicationStatus.INTERVIEW);
        if (!allowed) {
            throw ApiException.conflict("INVALID_STATUS_TRANSITION",
                    "当前状态「" + current.getLabel() + "」不能变更为「" + target.getLabel() + "」");
        }
        if (target == ApplicationStatus.ACCEPTED) {
            long accepted = applicationRepository.countByRecruitmentIdAndStatus(recruitment.getId(), ApplicationStatus.ACCEPTED);
            if (accepted >= recruitment.getQuota()) {
                throw ApiException.conflict("QUOTA_FULL", "该岗位名额已满，无法继续录取");
            }
        }
        String note = request.note() == null ? "" : request.note().trim();
        application.review(target, note, Instant.now(clock));
        return ViewMapper.toAdminApplicationView(applicationRepository.save(application));
    }

    private User requireAdmin(String username) {
        User user = userRepository.findWithClubByUsername(AuthService.normalizeUsername(username))
                .orElseThrow(() -> ApiException.unauthorized("登录状态已失效，请重新登录"));
        if (user.getRole() != Role.CLUB_ADMIN || user.getClub() == null) {
            throw ApiException.forbidden("仅社团管理员可以访问管理后台");
        }
        return user;
    }

    private Recruitment loadOwnedRecruitment(User admin, Long id) {
        Recruitment recruitment = recruitmentRepository.findByIdForUpdate(id)
                .orElseThrow(() -> ApiException.notFound("RECRUITMENT_NOT_FOUND", "没有找到这个招新岗位"));
        if (!recruitment.getClub().getId().equals(admin.getClub().getId())) {
            throw ApiException.forbidden("无权管理其他社团的岗位");
        }
        return recruitment;
    }

    private Map<Long, Map<ApplicationStatus, Long>> loadCounts(List<Long> recruitmentIds) {
        if (recruitmentIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Map<ApplicationStatus, Long>> result = new HashMap<>();
        for (Object[] row : applicationRepository.countByRecruitmentIds(recruitmentIds)) {
            Long recruitmentId = ((Number) row[0]).longValue();
            ApplicationStatus status = (ApplicationStatus) row[1];
            long count = ((Number) row[2]).longValue();
            result.computeIfAbsent(recruitmentId, key -> new EnumMap<>(ApplicationStatus.class)).put(status, count);
        }
        return result;
    }
}
