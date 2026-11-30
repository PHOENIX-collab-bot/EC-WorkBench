package com.ec.workbench.module.auth.vo;
import lombok.Data;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.List;
@Data
public class LoginVO {
    private String token;
    @JsonIgnore
    private String refreshToken;
    private String tokenType;
    private Long expiresIn;
    private Long userId;
    private String username;
    private List<String> roleCodes;
    private List<String> permissions;
}
