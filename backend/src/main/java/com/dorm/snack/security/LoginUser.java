package com.dorm.snack.security;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 当前登录用户（由 JWT 解析得到），作为 Spring Security 的 principal。
 */
@Data
@AllArgsConstructor
public class LoginUser {
    private Long id;
    private String username;
    private String nickname;
    private String role;
    private Long dormId;
}
