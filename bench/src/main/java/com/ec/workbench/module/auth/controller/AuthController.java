package com.ec.workbench.module.auth.controller;

import com.ec.workbench.common.result.Result;
import com.ec.workbench.module.auth.dto.LoginRequest;
import com.ec.workbench.module.auth.service.AuthService;
import com.ec.workbench.module.auth.vo.LoginVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    @Value("${auth.refresh-cookie.secure:true}")
    private boolean refreshCookieSecure;

    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody @Valid LoginRequest request, HttpServletResponse response) {
        LoginVO result = authService.login(request);
        setRefreshCookie(response, result.getRefreshToken(), Duration.ofSeconds(
                authService.refreshTokenLifetimeSeconds()));
        return Result.success(result);
    }

    @PostMapping("/refresh")
    public Result<LoginVO> refresh(@CookieValue(name = "ec_refresh", required = false) String refreshToken,
                                   HttpServletResponse response) {
        try {
            LoginVO result = authService.refresh(refreshToken);
            setRefreshCookie(response, result.getRefreshToken(), Duration.ofSeconds(
                    authService.refreshTokenLifetimeSeconds()));
            return Result.success(result);
        } catch (RuntimeException ex) {
            clearRefreshCookie(response);
            throw ex;
        }
    }

    @PostMapping("/logout")
    public Result<Void> logout(@CookieValue(name = "ec_refresh", required = false) String refreshToken,
                               HttpServletResponse response) {
        try {
            authService.logout(refreshToken);
        } finally {
            clearRefreshCookie(response);
        }
        return Result.success();
    }

    private void setRefreshCookie(HttpServletResponse response, String token, Duration maxAge) {
        ResponseCookie cookie = ResponseCookie.from("ec_refresh", token)
                .httpOnly(true)
                .secure(refreshCookieSecure)
                .sameSite("Strict")
                .path("/api/auth")
                .maxAge(maxAge)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void clearRefreshCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from("ec_refresh", "")
                .httpOnly(true)
                .secure(refreshCookieSecure)
                .sameSite("Strict")
                .path("/api/auth")
                .maxAge(Duration.ZERO)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
