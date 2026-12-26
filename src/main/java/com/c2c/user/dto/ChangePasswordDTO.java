package com.c2c.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改密码请求参数对象（登录用户校验原密码后修改）
 */
@Data
public class ChangePasswordDTO {

    /** 原密码 */
    @NotBlank(message = "old password is required")
    private String oldPassword;

    /** 新密码（长度 8-32 位） */
    @NotBlank(message = "new password is required")
    @Size(min = 8, max = 32, message = "password length must be 8-32")
    private String newPassword;
}
