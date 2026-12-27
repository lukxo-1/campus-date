# 学生注册实施计划

> 在当前会话内顺序执行，先测试后实现，使用 writing-plans 与 TDD 工作流，不分派子代理。

**目标：** 完成 POST /api/users/register，使用真实 MySQL、MyBatis-Plus 与 BCrypt，验证安全响应和并发唯一性。

**架构：** user 业务包内分离 controller、service、mapper、model 与 validation；复用统一响应、错误枚举和全局异常处理。

**技术栈：** JDK 17、Spring Boot 3.5.16、MyBatis-Plus 3.5.19、Spring Security Crypto、Jakarta Validation、真实 MySQL 与随机端口 HTTP 测试。

## 全局约束

- 以 [spec.md](spec.md)、[schema-review.md](schema-review.md) 和根目录 AGENTS.md 为准，表与规则已经用户确认。
- 仅手工执行确认后的表结构；应用启动和测试不得自动建表，不增加字段。
- 用户名 4～32 位 ASCII 字母数字下划线；学号 1～32 位 ASCII 字母数字；密码至少 8 码点、最多 72 UTF-8 字节，非全空白，确认密码原样匹配。
- 唯一索引分别约束用户名与学号，不能只依赖预查询；失败不返回原始 SQL 或密码。
- HTTP 200 成功返回字符串 userId、username、studentNo；400 校验错误，409 唯一冲突。
- 保留用户已存在的 ApiResponse.java、HealthEndpointTest.java 修改；local 配置不提交。

## 文件职责与接口

| 文件（生产 Java 根目录为 src/main/java/com/lukxo/campusdate） | 职责 |
| --- | --- |
| `docs/sql/001-create-app-user.sql` | 已确认 DDL，手工执行，非启动脚本 |
| `user/dto/UserRegisterDTO.java` | 四个输入字段，标准与组合约束，不生成包含密码的 toString |
| `user/vo/UserRegisterVO.java` | 只含 String userId、username、studentNo 的响应 |
| `user/entity/UserEntity.java` | 映射 app_user，排除密码的序列化与日志输出 |
| `user/validation/RegistrationRules.java` | 具名长度、正则和提示常量 |
| `user/validation/ValidRegistration.java` | 类型级密码组合校验注解 |
| `user/validation/RegistrationValidator.java` | ConstraintValidator，码点、UTF-8 字节、确认密码一致性 |
| `user/mapper/UserMapper.java` | BaseMapper<UserEntity>，@Mapper 自动发现 |
| `user/service/RegistrationService.java` | `UserRegisterVO register(UserRegisterDTO request)` 业务接口与方法契约 |
| `user/service/impl/RegistrationServiceImpl.java` | 实现业务接口，负责唯一性预查询、哈希、插入及冲突转换 |
| `user/controller/RegistrationController.java` | `POST /users/register`，@Valid 请求与统一响应 |
| `config/PasswordConfiguration.java` | PasswordEncoder Bean，成熟 BCrypt 实现，强度使用具名常量 |
| `common/api/ErrorCode.java` | 增加用户名、学号、通用注册冲突三个业务错误码 |
| `src/test/java/com/lukxo/campusdate/user/RegistrationHttpTest.java` | 真实 HTTP、数据库及编码器，含临时账号和并发验证 |
| `src/test/java/com/lukxo/campusdate/user/service/RegistrationServiceTest.java` | 注入技术故障验证冲突分类；仅隔离持久化故障，不 Mock HTTP 集成行为 |
| `docs/specs/student-registration/verification.md` | 实际红绿测试、DDL 执行与清理记录 |

## 任务一：已确认表与成功闭环

- [x] 从 schema-review.md 原样提取建表 SQL 保存到 docs/sql/001-create-app-user.sql，核对数据库没有同名表后手工执行，不覆盖已有表。
- [x] 核对 SHOW CREATE TABLE 和唯一索引，记录建表结果。
- [x] 新建 RegistrationHttpTest：随机账号通过真实 HTTP 提交四个字段，断言 HTTP 200、字符串 ID、安全字段、真实数据库哈希和 matches；每次测试后只删除自己记录的账号。

```java
ResponseEntity<JsonNode> response = restTemplate.postForEntity(
        "/users/register", requestBody, JsonNode.class);
assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
assertThat(response.getBody().path("data").path("userId").isTextual()).isTrue();
```

- [x] 执行 `./mvnw -B -ntp '-Dtest=RegistrationHttpTest#validRegistrationPersistsHashAndReturnsSafeData' test`，观察 404 对 200 的有效红灯。
- [x] 引入 spring-security-crypto，版本由 Boot 管理，不引入 Web Security Starter；建立最小成功路径与只读响应，运行相同测试至绿。

## 任务二：字段与密码校验

- [x] 参数化 HTTP 测试覆盖必填、非法用户名/学号、长度、密码过短、全空白、超过 72 字节、确认密码不匹配；断言 400 且数据库没有对应记录。
- [x] 执行 `./mvnw -B -ntp '-Dtest=RegistrationHttpTest#invalidRegistrationIsRejectedWithoutInsert' test`，观察无校验时接受请求或返回错误状态的红灯。
- [x] 为 UserRegisterDTO 添加标准字段校验和 ValidRegistration 类型级校验，RegistrationValidator 用 codePointCount、UTF-8 字节和原样相等检查密码。
- [x] 新增合法边界测试：32 位字段、72 字节密码、8 个补充平面字符，以及两账号相同密码的不同哈希。执行 RegistrationHttpTest 验证正确结果。

## 任务三：重复与并发

- [x] 写重复用户名、学号和大小写变化的 409 断言，先观察失败再实现明确业务错误枚举及预查询。
- [x] 并发两个请求使用相同用户名或学号，断言 1 成功、1 冲突，数据库匹配记录只有 1；两个任务使用独立原子账号标识、同步开始与有界等待。
- [x] 添加 Service 故障注入测试：MySQL 1062 唯一索引冲突转换为对应错误；未知索引返回注册冲突；其他数据库错误原样传播，不能伪装成业务失败。
- [x] 处理 DuplicateKeyException 的 MySQL 原始原因，匹配具名索引；实际并发测试和数据库唯一索引验证同时通过。
- [x] 执行 `./mvnw -B -ntp verify`，提交本轮实现与测试。

## 任务四：交付

- [x] 执行 `./mvnw -B -ntp clean verify`，确认新旧测试全部通过，临时账号已清理。
- [x] 检查 JAR 只有密码组件而无 Security Web 过滤链和测试类，local 配置仍未跟踪。
- [x] 独立运行 JAR，真实注册并校验数据库哈希、安全响应和重复 409；只清理本次验收账号，停止验收进程。
- [x] 更新 README、需求状态、schema-review.md 和验证记录；记录真实建表及测试结果。
- [x] 只提交本轮变更，快进合入 main 并推送，核对远程与保留的用户修改。
