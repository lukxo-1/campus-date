# 学生注册：用户表结构审阅草案

状态：用户已确认表结构及 BCrypt 方案；2026-12-27 已在 campus_date 执行并核对本文件中的 SQL。

## 已确认约束

- 注册填写用户名、学号、密码和确认密码。
- 用户名唯一，学号唯一，一个学生只能注册一个账号。
- 密码存 BCrypt 哈希，确认密码不入库。
- 执行建表前必须先由用户审阅并确认字段、类型、约束、索引及 SQL。

## 建议表结构

表名建议为 `app_user`。本轮只承载学生注册需要的信息。

| 字段 | 类型 | 非空 | 含义与建议 |
| --- | --- | --- | --- |
| id | BIGINT | 是 | 主键，由 MyBatis-Plus ASSIGN_ID 生成，不设置数据库自增 |
| username | VARCHAR(32) | 是 | 用户名，建立独立唯一索引，上限 32 个字符 |
| student_no | VARCHAR(32) | 是 | 学号，建立独立唯一索引，上限 32 个字符，使用字符串保留前导零 |
| password_hash | VARCHAR(100) | 是 | BCrypt 哈希，使用 ASCII 区分大小写存储；不保存原始密码 |
| created_at | DATETIME(3) | 是 | 创建时间，由数据库生成默认值 |
| updated_at | DATETIME(3) | 是 | 最近修改时间，由数据库维护 |

表结构建议暂不加入昵称、头像、手机号、软删除、预约信用等尚未进入当前迭代的字段。

## 索引与匹配规则建议

- PRIMARY KEY (id)：定位用户记录。
- uk_app_user_username (username)：保证用户名唯一。
- uk_app_user_student_no (student_no)：保证学号唯一。
- 两个单独的唯一索引，不能用联合唯一索引代替；联合索引只能防止用户名与学号组合重复。
- 用户名和学号按不区分大小写的规则匹配，下面 SQL 的表排序规则落实这一行为。
- 用户名与学号的输入校验、空白规范化等仍需在注册接口规格中明确，不能只依赖字段非空约束。

## 已确认 SQL（手工执行，不随应用自动执行）

```sql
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
```

此 SQL 不执行 USE、不创建数据库、不删除或覆盖已有表。本次在确认同名表不存在后，仅在项目数据库 campus_date 执行，实际脚本为 docs/sql/001-create-app-user.sql。
