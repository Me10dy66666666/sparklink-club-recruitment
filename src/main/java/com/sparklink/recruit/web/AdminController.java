package com.sparklink.recruit.web;

import com.sparklink.recruit.domain.ApplicationStatus;
import com.sparklink.recruit.dto.ApplicationDtos.AdminApplicationView;
import com.sparklink.recruit.dto.ApplicationDtos.ReviewRequest;
import com.sparklink.recruit.dto.RecruitmentDtos.AdminRecruitmentView;
import com.sparklink.recruit.dto.RecruitmentDtos.StatusRequest;
import com.sparklink.recruit.dto.RecruitmentDtos.UpsertRequest;
import com.sparklink.recruit.exception.ApiException;
import com.sparklink.recruit.service.AdminService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/recruitments")
    public List<AdminRecruitmentView> listRecruitments(@AuthenticationPrincipal UserDetails principal) {
        return adminService.listRecruitments(username(principal));
    }

    @PostMapping("/recruitments")
    public ResponseEntity<AdminRecruitmentView> createRecruitment(@AuthenticationPrincipal UserDetails principal,
                                                                  @Valid @RequestBody UpsertRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.createRecruitment(username(principal), request));
    }

    @PutMapping("/recruitments/{id}")
    public AdminRecruitmentView updateRecruitment(@AuthenticationPrincipal UserDetails principal, @PathVariable Long id,
                                                  @Valid @RequestBody UpsertRequest request) {
        return adminService.updateRecruitment(username(principal), id, request);
    }

    @PatchMapping("/recruitments/{id}/status")
    public AdminRecruitmentView changeRecruitmentStatus(@AuthenticationPrincipal UserDetails principal, @PathVariable Long id,
                                                        @Valid @RequestBody StatusRequest request) {
        return adminService.changeRecruitmentStatus(username(principal), id, request);
    }

    @DeleteMapping("/recruitments/{id}")
    public ResponseEntity<Void> deleteRecruitment(@AuthenticationPrincipal UserDetails principal, @PathVariable Long id) {
        adminService.deleteRecruitment(username(principal), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/applications")
    public List<AdminApplicationView> listApplications(@AuthenticationPrincipal UserDetails principal,
                                                       @RequestParam(required = false) Long recruitmentId,
                                                       @RequestParam(required = false) ApplicationStatus status) {
        return adminService.listApplications(username(principal), recruitmentId, status);
    }

    @PatchMapping("/applications/{id}/status")
    public AdminApplicationView review(@AuthenticationPrincipal UserDetails principal, @PathVariable Long id,
                                       @Valid @RequestBody ReviewRequest request) {
        return adminService.review(username(principal), id, request);
    }

    private String username(UserDetails principal) {
        if (principal == null) {
            throw ApiException.unauthorized("请先登录后再操作");
        }
        return principal.getUsername();
    }
}
