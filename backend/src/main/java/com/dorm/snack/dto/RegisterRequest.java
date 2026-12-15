package com.dorm.snack.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class RegisterRequest {
    @NotBlank(message = "账号不能为空")
    @Size(min = 4, max = 20, message = "账号长度 4-20 位")
    private String username;
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度 6-32 位")
    private String password;
    @NotBlank(message = "昵称不能为空")
    private String nickname;
    private String phone;
    private Long dormId;
}
