package com.sparklink.recruit.web;

import com.sparklink.recruit.dto.AuthDtos.CsrfView;
import com.sparklink.recruit.dto.AuthDtos.RegisterRequest;
import com.sparklink.recruit.dto.AuthDtos.SessionView;
import com.sparklink.recruit.dto.AuthDtos.UserView;
import com.sparklink.recruit.exception.ApiException;
import com.sparklink.recruit.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/csrf")
    public CsrfView csrf(CsrfToken csrfToken) {
        return new CsrfView(csrfToken.getToken(), csrfToken.getHeaderName());
    }

    @PostMapping("/register")
    public ResponseEntity<UserView> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @GetMapping("/session")
    public SessionView session(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return new SessionView(false, null);
        }
        return new SessionView(true, authService.getUserView(authentication.getName()));
    }

    @GetMapping("/me")
    public UserView me(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw ApiException.unauthorized("请先登录后再操作");
        }
        return authService.getUserView(authentication.getName());
    }
}
