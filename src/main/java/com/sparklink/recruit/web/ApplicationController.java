package com.sparklink.recruit.web;

import com.sparklink.recruit.dto.ApplicationDtos.ApplicationView;
import com.sparklink.recruit.dto.ApplicationDtos.CreateRequest;
import com.sparklink.recruit.exception.ApiException;
import com.sparklink.recruit.service.ApplicationService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    public ResponseEntity<ApplicationView> apply(@AuthenticationPrincipal UserDetails principal,
                                                 @Valid @RequestBody CreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationService.apply(username(principal), request));
    }

    @GetMapping("/mine")
    public List<ApplicationView> mine(@AuthenticationPrincipal UserDetails principal) {
        return applicationService.mine(username(principal));
    }

    @PostMapping("/{id}/withdraw")
    public ApplicationView withdraw(@AuthenticationPrincipal UserDetails principal, @PathVariable Long id) {
        return applicationService.withdraw(username(principal), id);
    }

    private String username(UserDetails principal) {
        if (principal == null) {
            throw ApiException.unauthorized("请先登录后再操作");
        }
        return principal.getUsername();
    }
}
