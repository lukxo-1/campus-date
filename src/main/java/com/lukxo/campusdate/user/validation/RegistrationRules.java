package com.lukxo.campusdate.user.validation;

/** 注册输入的长度、格式及中文提示，集中维护，避免校验规则中散落魔法值。 */
public final class RegistrationRules {

    public static final int MIN_PASSWORD_CODE_POINTS = 8;
    public static final int MAX_PASSWORD_BYTES = 72;
    public static final String USERNAME_PATTERN = "[A-Za-z0-9_]{4,32}";
    public static final String STUDENT_NO_PATTERN = "[A-Za-z0-9]{1,32}";
    public static final String USERNAME_REQUIRED = "用户名不能为空";
    public static final String USERNAME_INVALID = "用户名须为4至32位字母、数字或下划线";
    public static final String STUDENT_NO_REQUIRED = "学号不能为空";
    public static final String STUDENT_NO_INVALID = "学号须为1至32位字母或数字";
    public static final String PASSWORD_REQUIRED = "密码不能为空";
    public static final String CONFIRM_PASSWORD_REQUIRED = "确认密码不能为空";
    public static final String PASSWORD_TOO_SHORT = "密码至少包含8个字符";
    public static final String PASSWORD_TOO_LONG = "密码UTF-8编码不能超过72字节";
    public static final String PASSWORD_MISMATCH = "两次输入的密码不一致";
    public static final String REGISTRATION_INVALID = "注册信息不符合要求";

    private RegistrationRules() {
    }
}
