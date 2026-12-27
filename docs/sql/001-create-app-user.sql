CREATE TABLE app_user (
    id BIGINT NOT NULL COMMENT '用户主键，由应用生成',
    username VARCHAR(32) NOT NULL COMMENT '用户名',
    student_no VARCHAR(32) NOT NULL COMMENT '学号',
    password_hash VARCHAR(100) CHARACTER SET ascii COLLATE ascii_bin
        NOT NULL COMMENT 'BCrypt 密码哈希',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        COMMENT '创建时间',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最近修改时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_app_user_username (username),
    UNIQUE KEY uk_app_user_student_no (student_no)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '学生注册账号';
