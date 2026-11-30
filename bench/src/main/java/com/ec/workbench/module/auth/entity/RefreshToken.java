package com.ec.workbench.module.auth.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RefreshToken {
    private Long id;
    private Long merchantId;
    private Long userId;
    private String familyId;
    private String tokenHash;
    private LocalDateTime expiresAt;
    private LocalDateTime revokedAt;
    private String replacedByHash;
    private LocalDateTime createdAt;
    private LocalDateTime lastUsedAt;
}
