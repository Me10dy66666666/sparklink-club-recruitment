package com.sparklink.recruit.service;

import com.sparklink.recruit.domain.Role;
import com.sparklink.recruit.domain.User;
import com.sparklink.recruit.dto.AuthDtos.RegisterRequest;
import com.sparklink.recruit.dto.AuthDtos.UserView;
import com.sparklink.recruit.exception.ApiException;
import com.sparklink.recruit.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, Clock clock) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Transactional
    public UserView register(RegisterRequest request) {
        String username = normalizeUsername(request.username());
        if (userRepository.existsByUsername(username)) {
            throw ApiException.conflict("DUPLICATE_USERNAME", "该用户名已被注册，换一个试试");
        }
        User user = new User(
                username,
                passwordEncoder.encode(request.password()),
                request.displayName().trim(),
                request.email().trim().toLowerCase(Locale.ROOT),
                Role.STUDENT,
                null,
                Instant.now(clock));
        return ViewMapper.toUserView(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public UserView getUserView(String username) {
        User user = userRepository.findWithClubByUsername(normalizeUsername(username))
                .orElseThrow(() -> ApiException.unauthorized("登录状态已失效，请重新登录"));
        return ViewMapper.toUserView(user);
    }

    public static String normalizeUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }
}
