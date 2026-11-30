package com.ec.workbench.module.auth.service.impl;

import com.ec.workbench.common.exception.BusinessException;
import com.ec.workbench.module.auth.dto.LoginRequest;
import com.ec.workbench.module.auth.service.AuthService;
import com.ec.workbench.module.auth.vo.LoginVO;
import com.ec.workbench.module.rbac.mapper.SysMenuMapper;
import com.ec.workbench.module.rbac.mapper.SysRoleMapper;
import com.ec.workbench.security.JwtProperties;
import com.ec.workbench.security.JwtUtil;
import com.ec.workbench.security.LoginUser;
import com.ec.workbench.security.CustomUserDetailsService;
import com.ec.workbench.module.auth.entity.RefreshToken;
import com.ec.workbench.module.auth.mapper.RefreshTokenMapper;
import com.ec.workbench.module.auth.service.RefreshTokenRevocationService;
import org.springframework.security.core.AuthenticationException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final JwtProperties jwtProperties;
    private final SysRoleMapper sysRoleMapper;
    private final SysMenuMapper sysMenuMapper;
    private final CustomUserDetailsService userDetailsService;
    private final RefreshTokenMapper refreshTokenMapper;
    private final RefreshTokenRevocationService revocationService;
    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginVO login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        return issueTokens(loginUser.getUserId(), loginUser.getUsername());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginVO refresh(String refreshToken) {
        String tokenHash = hash(refreshToken);
        RefreshToken current = refreshTokenMapper.selectByHash(tokenHash);
        if (current == null) {
            throw new BusinessException(401, "refreshToken无效");
        }
        if (current.getRevokedAt() != null) {
            revocationService.revokeFamily(current.getFamilyId());
            throw new BusinessException(401, "检测到重复使用的refreshToken，会话已撤销");
        }
        if (current.getExpiresAt() == null || !current.getExpiresAt().isAfter(LocalDateTime.now())) {
            refreshTokenMapper.revokeByHash(tokenHash);
            throw new BusinessException(401, "refreshToken已过期，请重新登录");
        }
        Long userId = current.getUserId();
        String username;
        try {
            LoginUser user = userDetailsService.loadUserById(userId);
            username = user.getUsername();
        } catch (AuthenticationException ex) {
            throw new BusinessException(401, "用户不可用，请重新登录");
        }
        String nextRefreshToken = randomToken();
        String nextHash = hash(nextRefreshToken);
        RefreshToken next = newRefreshToken(userId, current.getFamilyId(), nextHash);
        refreshTokenMapper.insert(next);
        if (refreshTokenMapper.revokeAndReplace(current.getId(), nextHash) != 1) {
            throw new BusinessException(401, "refreshToken已被使用，请重新登录");
        }
        return buildLoginVo(userId, username, nextRefreshToken, next.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        RefreshToken current = refreshTokenMapper.selectByHash(hash(refreshToken));
        if (current != null && current.getFamilyId() != null) {
            revocationService.revokeFamily(current.getFamilyId());
        }
    }

    @Override
    public long refreshTokenLifetimeSeconds() {
        return jwtProperties.getRefreshExpireSeconds() == null
                ? 2_592_000L : jwtProperties.getRefreshExpireSeconds();
    }

    private LoginVO issueTokens(Long userId, String username) {
        String refreshToken = randomToken();
        RefreshToken session = newRefreshToken(userId, java.util.UUID.randomUUID().toString(), hash(refreshToken));
        refreshTokenMapper.insert(session);
        return buildLoginVo(userId, username, refreshToken, session.getId());
    }

    private LoginVO buildLoginVo(Long userId, String username, String refreshToken, Long sessionId) {
        String token = jwtUtil.generateAccessToken(userId, username, sessionId);
        List<String> roleCodes = sysRoleMapper.selectRoleCodesByUserId(userId);
        List<String> permissions = sysMenuMapper.selectPermsByUserId(userId);

        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setRefreshToken(refreshToken);
        vo.setTokenType(jwtProperties.getTokenPrefix().trim());
        vo.setExpiresIn(jwtProperties.getExpireSeconds());
        vo.setUserId(userId);
        vo.setUsername(username);
        vo.setRoleCodes(roleCodes);
        vo.setPermissions(permissions);
        return vo;
    }

    private RefreshToken newRefreshToken(Long userId, String familyId, String tokenHash) {
        RefreshToken token = new RefreshToken();
        token.setUserId(userId);
        token.setFamilyId(familyId);
        token.setTokenHash(tokenHash);
        token.setExpiresAt(LocalDateTime.now().plusSeconds(refreshTokenLifetimeSeconds()));
        return token;
    }

    private String randomToken() {
        byte[] value = new byte[32];
        secureRandom.nextBytes(value);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private String hash(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new BusinessException(401, "refreshToken无效");
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(digest.length * 2);
            for (byte value : digest) {
                result.append(String.format("%02x", value));
            }
            return result.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("无法计算凭证摘要", ex);
        }
    }

}
