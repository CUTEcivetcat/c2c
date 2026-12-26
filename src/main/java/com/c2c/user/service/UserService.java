package com.c2c.user.service;

import com.c2c.user.dto.*;

/**
 * 用户服务接口
 * <p>覆盖用户账号全生命周期业务：验证码发送与登录、密码登录、注册、找回密码、
 * 手机号绑定、退出登录，以及个人信息的查询与修改等能力。</p>
 */
public interface UserService {

    /** 发送验证码（不返回）*/
    void sendVerificationCode(String account);

    /** 发送验证码并返回（开发模式） */
    String sendVerificationCodeAndReturn(String account);

    /** 验证码登录（不存在则自动注册）*/
    LoginVO loginByCode(String account, String smsCode);

    /** 密码登录（智能识别手机号/邮箱）*/
    LoginVO loginByPassword(String account, String password);

    /** 注册 */
    void register(RegisterDTO dto);

    /** 微信小程序登录（按 openid 查找或自动注册） */
    LoginVO loginByWechat(WechatLoginDTO dto);

    /** 绑定邮箱（需先发邮箱验证码） */
    void bindEmail(Long userId, String email, String code);

    /** 找回密码 */
    void resetPassword(ResetPasswordDTO dto);

    /** 修改密码（校验原密码，成功后使该用户全部已签发令牌失效） */
    void changePassword(Long userId, String oldPassword, String newPassword);

    /** 绑定手机号 */
    void bindPhone(Long userId, String phone, String smsCode);

    /** 退出登录 */
    void logout(String token);

    /** 用刷新令牌换发新的登录令牌（旋转刷新令牌，旧刷新令牌即刻失效） */
    com.c2c.user.dto.LoginVO refresh(String refreshToken);

    /** 个人信息 */
    UserVO getProfile(Long userId);

    /** 修改个人信息（昵称、头像、性别、简介等，非空字段才会更新） */
    void updateProfile(Long userId, String nickname, String avatarUrl, Integer gender, String bio);

    /** 获取用户公开信息（供其他用户查看） */
    UserVO getUserPublicInfo(Long userId);

    /** 批量获取用户公开信息，返回 userId -> UserVO，供列表页一次性装配避免 N+1 */
    java.util.Map<Long, UserVO> listPublicInfoByIds(java.util.Collection<Long> userIds);
}



