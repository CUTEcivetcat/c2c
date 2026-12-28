package com.c2c.user.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户实体：账号、资料与信誉分。
 * role=1 表示管理员（见 AdminAuthController），status=0 表示已禁用。
 */
@Data
@TableName("user")
public class User {

    /** 用户 ID */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户名 */
    private String username;

    /** 密码（BCrypt 加密存储，JSON 序列化时忽略） */
    @JsonIgnore
    private String password;

    /** 手机号 */
    private String phone;

    /** 邮箱 */
    private String email;

    /** 邮箱是否已验证：0 未验证 / 1 已验证 */
    private Integer emailVerified;

    /** 微信 openid（微信登录的唯一标识，可空；JSON 序列化时忽略） */
    @JsonIgnore
    private String openid;

    /** 注册来源：email / wechat / phone */
    private String loginSource;

    /** 头像 URL */
    private String avatarUrl;

    /** 昵称 */
    private String nickname;

    /** 待审核昵称（修改昵称提交审核后暂存，通过后生效） */
    private String nicknamePending;

    /** 昵称状态：0 正常 / 1 审核中 */
    private Integer nicknameStatus;

    /** 个人简介 */
    private String bio;

    /** 性别：0 未知 / 1 男 / 2 女 */
    private Integer gender;

    /** 账号状态：1 正常 / 0 禁用 */
    private Integer status;

    /** 角色：0=普通用户，1=管理员, 2=审核 */
    private Integer role;

    /** 二级密码（BCrypt 加密）：删除账户等高危操作二次校验；JSON 序列化时忽略 */
    @JsonIgnore
    private String secondaryPwd;

    /** 管理员等级：0 非管理员 / 1 次级·子级管理员 / 2 总管理员(admin，最高权限) */
    private Integer adminLevel;

    /** 管理员权限码（逗号分隔，模块级）；admin_level=2 视为全部权限 */
    private String adminPerms;

    /** 令牌版本：改密/封禁/角色权限变更时递增，使已签发的全部 token 立即失效 */
    private Integer tokenVersion;

    /** 信誉分（0~5） */
    private BigDecimal reputationScore;

    /** 账户余额 */
    private BigDecimal balance;

    /** 最近登录时间 */
    private LocalDateTime lastLoginAt;

    /** 创建时间（自动填充） */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /** 更新时间（自动填充） */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
