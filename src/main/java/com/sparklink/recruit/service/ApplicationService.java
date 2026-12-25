package com.sparklink.recruit.service;

import com.sparklink.recruit.domain.ApplicationStatus;
import com.sparklink.recruit.domain.RecruitApplication;
import com.sparklink.recruit.domain.Recruitment;
import com.sparklink.recruit.domain.Role;
import com.sparklink.recruit.domain.User;
import com.sparklink.recruit.dto.ApplicationDtos.ApplicationView;
import com.sparklink.recruit.dto.ApplicationDtos.CreateRequest;
import com.sparklink.recruit.exception.ApiException;
import com.sparklink.recruit.repository.RecruitApplicationRepository;
import com.sparklink.recruit.repository.RecruitmentRepository;
import com.sparklink.recruit.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApplicationService {

    private final RecruitApplicationRepository applicationRepository;
    private final RecruitmentRepository recruitmentRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    public ApplicationService(RecruitApplicationRepository applicationRepository, RecruitmentRepository recruitmentRepository,
                              UserRepository userRepository, Clock clock) {
        this.applicationRepository = applicationRepository;
        this.recruitmentRepository = recruitmentRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Transactional
    public ApplicationView apply(String username, CreateRequest request) {
        User student = requireStudent(username);
        LocalDate today = LocalDate.now(clock);
        Instant now = Instant.now(clock);
        Recruitment recruitment = recruitmentRepository.findByIdForUpdate(request.recruitmentId())
                .orElseThrow(() -> ApiException.notFound("RECRUITMENT_NOT_FOUND", "没有找到这个招新岗位"));
        if (!recruitment.isAccepting(today)) {
            throw ApiException.conflict("RECRUITMENT_CLOSED", "这个岗位已停止接收报名，去看看其他岗位吧");
        }

        String phone = request.phone().trim();
        String motivation = request.motivation().trim();
        String experience = request.experience() == null ? "" : request.experience().trim();

        RecruitApplication existing = applicationRepository
                .findByRecruitmentIdAndApplicantId(recruitment.getId(), student.getId())
                .orElse(null);
        if (existing != null) {
            if (existing.getStatus() != ApplicationStatus.WITHDRAWN) {
                throw ApiException.conflict("ALREADY_APPLIED", "你已经报名过这个岗位，可以在「我的报名」查看进度");
            }
            existing.resubmit(phone, motivation, experience, now);
            return ViewMapper.toApplicationView(applicationRepository.save(existing), today);
        }

        RecruitApplication application = new RecruitApplication(
                recruitment, student, phone, motivation, experience, ApplicationStatus.PENDING, null, now);
        return ViewMapper.toApplicationView(applicationRepository.save(application), today);
    }

    @Transactional(readOnly = true)
    public List<ApplicationView> mine(String username) {
        User student = requireStudent(username);
        LocalDate today = LocalDate.now(clock);
        return applicationRepository.findByApplicantIdOrderByUpdatedAtDesc(student.getId()).stream()
                .map(application -> ViewMapper.toApplicationView(application, today))
                .toList();
    }

    @Transactional
    public ApplicationView withdraw(String username, Long applicationId) {
        User student = requireStudent(username);
        RecruitApplication application = applicationRepository.findDetailById(applicationId)
                .orElseThrow(() -> ApiException.notFound("APPLICATION_NOT_FOUND", "没有找到这条报名记录"));
        if (!application.getApplicant().getId().equals(student.getId())) {
            throw ApiException.forbidden("只能撤回自己的报名");
        }
        if (!application.getStatus().isWithdrawable()) {
            throw ApiException.conflict("INVALID_STATUS_TRANSITION", "当前状态不可撤回");
        }
        application.withdraw(Instant.now(clock));
        return ViewMapper.toApplicationView(applicationRepository.save(application), LocalDate.now(clock));
    }

    private User requireStudent(String username) {
        User user = userRepository.findWithClubByUsername(AuthService.normalizeUsername(username))
                .orElseThrow(() -> ApiException.unauthorized("登录状态已失效，请重新登录"));
        if (user.getRole() != Role.STUDENT) {
            throw ApiException.forbidden("只有学生账号可以操作报名");
        }
        return user;
    }
}
