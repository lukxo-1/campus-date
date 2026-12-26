# 接口前缀、双环境与本地服务实施计划

**目标：** 使用 YAML 统一应用路径，仅保留 local/dev 两份配置并接入实际本地 MySQL、Redis。

**架构：** Spring Boot 上下文路径与 Profiles 配置，复用自动配置创建 JDBC 数据源及 Redis 客户端。

**约束：** 遵守根目录 AGENTS.md；不添加额外前缀配置类、不引入 MQ、不覆盖用户已有修改。

## 任务一：统一上下文路径

- [x] 使用真实 HTTP 绝对 URI 断言 `/api/actuator/health` 返回 200；断言无前缀和重复前缀返回 404。
- [x] 运行前缀配置和健康检查测试，观察 context-path 缺失与 HTTP 404 的红灯。
- [x] 使用 `server.servlet.context-path: /api` 配置前缀，删除不必要的 Java 配置类。
- [x] Controller 保留相对映射，运行测试至绿。

## 任务二：只保留两份 YAML

- [x] 配置测试增加 application.yml 不存在的断言，实际运行并观察失败。
- [x] 删除公共 application.yml，local/dev 包含各自完整配置，分别使用 DEBUG、INFO 日志级别。
- [x] 启动显式选择环境；Surefire 测试默认选择 local，不使用额外默认配置类。
- [x] 验证真实 Spring 配置加载和无公共 YAML 的构建结果。

## 任务三：接入实际本地服务

- [x] 检查 MySQL 和 Redis 端口及认证；Redis 未认证返回 NOAUTH，经用户确认后验证给定密码。
- [x] POM 引入 MySQL 驱动与 Spring Data Redis，并按用户要求用 MyBatis-Plus Spring Boot 3 Starter 提供持久化与 JDBC，不引入 MQ。
- [x] local 直接填写本机连接与密码，加入 Git 忽略；dev 密码使用占位符，删除本轮新增的 `.env` 与示例文件。
- [x] 编写真实服务集成测试，MySQL 查询项目数据库，Redis 使用临时命名空间及 TTL 执行读写清理。
- [x] 观察 MySQL 测试因数据库不存在而断言失败，再创建空 campus_date 数据库。
- [x] MP 自动发现测试 Mapper 并执行真实只读查询；通过有效配置测试观察启动横幅开关的红灯，再显式配置驼峰、ASSIGN_ID 与横幅开关。
- [x] 运行 `./mvnw -B -ntp clean verify`，确认所有本地服务与 MP 回归通过。

## 任务四：交付

- [x] 执行 `./mvnw -B -ntp clean verify`，读取 Surefire 测试汇总。
- [x] 检查本地 JAR 只包含两份环境 YAML，不含测试接口或前缀配置类；Git 只提交 dev，local 不上传。
- [x] 使用 local 与 dev 分别独立启动 JAR，验证环境日志、健康检查、前缀边界及必要服务依赖，关闭本次启动进程。
- [x] 更新 README、AGENTS.md、verification.md；检查差异和凭据忽略规则。
- [x] 只提交本轮变更，保留用户修改；快进合入 main 并推送，核对远程结果。
