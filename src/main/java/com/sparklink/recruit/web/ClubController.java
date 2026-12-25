package com.sparklink.recruit.web;

import com.sparklink.recruit.domain.ClubCategory;
import com.sparklink.recruit.dto.ClubDtos.ClubDetailView;
import com.sparklink.recruit.dto.ClubDtos.ClubSummaryView;
import com.sparklink.recruit.service.ClubService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clubs")
public class ClubController {

    private final ClubService clubService;

    public ClubController(ClubService clubService) {
        this.clubService = clubService;
    }

    @GetMapping
    public List<ClubSummaryView> list(@RequestParam(required = false) ClubCategory category,
                                      @RequestParam(required = false) String q) {
        return clubService.list(category, q);
    }

    @GetMapping("/{id}")
    public ClubDetailView detail(@PathVariable Long id) {
        return clubService.detail(id);
    }
}
