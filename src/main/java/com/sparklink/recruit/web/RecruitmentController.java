package com.sparklink.recruit.web;

import com.sparklink.recruit.domain.ClubCategory;
import com.sparklink.recruit.domain.RecruitmentStatus;
import com.sparklink.recruit.dto.RecruitmentDtos.RecruitmentView;
import com.sparklink.recruit.service.RecruitmentService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/recruitments")
public class RecruitmentController {

    private final RecruitmentService recruitmentService;

    public RecruitmentController(RecruitmentService recruitmentService) {
        this.recruitmentService = recruitmentService;
    }

    @GetMapping
    public List<RecruitmentView> list(@RequestParam(required = false) ClubCategory category,
                                      @RequestParam(required = false) String q,
                                      @RequestParam(defaultValue = "OPEN") RecruitmentStatus status) {
        return recruitmentService.listPublic(category, q, status);
    }

    @GetMapping("/{id}")
    public RecruitmentView detail(@PathVariable Long id) {
        return recruitmentService.getPublic(id);
    }
}
