package com.sparklink.recruit.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "用户名不能为空")
            @Pattern(regexp = "^[A-Za-z0-9_.]{4,20}$", message = "用户名需为 4-20 位字母、数字、下划线或点")
            String username,
            @NotBlank(message = "密码不能为空")
            @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,64}$", message = "密码需为 8-64 位且同时包含字母和数字")
            String password,
            @NotBlank(message = "显示名不能为空")
            @Size(min = 2, max = 20, message = "显示名需为 2-20 个字符")
            String displayName,
            @NotBlank(message = "邮箱不能为空")
            @Email(message = "邮箱格式不正确")
            @Size(max = 120, message = "邮箱不能超过 120 个字符")
            String email) {
    }

    public record UserView(
            Long id,
            String username,
            String displayName,
            String email,
            String role,
            String roleLabel,
            Long clubId,
            String clubName,
            String clubBadge,
            String clubAccent) {
    }

    public record CsrfView(String token, String headerName) {
    }

    public record SessionView(boolean authenticated, UserView user) {
    }

    public record MessageView(String message) {
    }
}
