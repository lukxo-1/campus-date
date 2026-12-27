# 校园有约（campus-date）

面向体育场馆、实验室等校园公共资源的预约与调度平台。

项目采用增量迭代、渐进明细和及时设计的方式，按功能纵向切片推进。具体功能在对应迭代中讨论、定义规格并实现。

## 当前进度

已建立最小后端工程：应用启动入口、健康检查、真实 HTTP 测试和 Maven Wrapper。

已实现接口通用基础：统一响应、集中错误码、业务异常、系统异常、全局异常处理及请求体参数校验。

应用接口统一使用 `/api` 前缀，仅保留本地和开发两份环境 YAML，已接入本机 MySQL 与 Redis。

已完成学生注册：必填用户名、学号和两次密码，用户名与学号分别唯一，密码使用 BCrypt 哈希存储。

采用单体应用、单 Maven 模块、按业务分包的结构。业务包在开发对应功能时创建，包内按需划分 Controller、Service、Mapper 和数据对象。

### 业务对象职责

| 类型 | 当前注册模块示例 | 职责 |
| --- | --- | --- |
| Entity（持久化实体） | `user.entity.UserEntity` | 对应 app_user 表，供 Mapper 和业务内部处理使用 |
| DTO（数据传输对象） | `user.dto.UserRegisterDTO` | 承接注册请求、参数校验和确认密码 |
| VO（接口返回对象） | `user.vo.UserRegisterVO` | 只返回 userId、username、studentNo 三个安全字段 |

Controller 接收 DTO；Service 将需要入库的字段显式映射到 Entity，经 Mapper 写入后构造 VO；Controller 用 ApiResponse 包装 VO 返回。Entity 不直接充当请求或响应对象，确认密码不进入 Entity。

对象采用普通 Java 类和成员变量，配合 Lombok 生成必要方法，不使用 record。核心类和关键逻辑用中文注释说明职责及原因，不重复解释普通赋值。

Service 接口与实现分开，Controller 通过构造方法依赖接口。当前注册服务结构为：

```text
user/service/
├── RegistrationService.java             # 注册业务接口与方法契约
└── impl/
    └── RegistrationServiceImpl.java     # 注册流程、密码编码与持久化实现
```

## 技术基线

| 组件 | 版本或用途 |
| --- | --- |
| Java | JDK 17 |
| Spring Boot | 3.5.16，使用 Spring MVC |
| Maven | 3.9.11，由 Maven Wrapper 固定 |
| Actuator | 健康检查 |
| Validation | 使用 Spring Boot 管理的 Jakarta Bean Validation 实现，校验请求体参数 |
| MyBatis-Plus | 3.5.19，使用 Spring Boot 3 Starter，自动引入 JDBC |
| MySQL Connector/J | 连接本地 MySQL，版本由 Spring Boot 管理 |
| Spring Data Redis / Lettuce | 连接本地 Redis，版本由 Spring Boot 管理 |
| Lombok | 使用 Spring Boot 管理的版本，编译期简化样板代码，不打入可执行 JAR |
| Hutool | 5.8.48，提供按需使用的通用工具 |
| JUnit 5 / Spring Boot Test | 随机端口的真实 HTTP 测试 |

启动应用及运行集成测试需要本地 MySQL、Redis 在线。Redisson 分布式能力及消息队列随具体功能需要再接入。

## 本地开发

准备 JDK 17，并在项目根目录执行命令。首次运行 Wrapper 会下载指定版本的 Maven，首次构建会下载依赖，需要网络。

本地项目根目录为 `ai-coding/campus-date/`，在 IDE 中打开该目录。目录组织如下：

```text
ai-coding/
└── campus-date/        # Git 仓库与 Maven 工程根目录
    ├── AGENTS.md
    ├── README.md
    ├── pom.xml
    ├── mvnw
    ├── mvnw.cmd
    ├── .mvn/
    ├── docs/
    ├── src/
    └── target/         # 本地构建产物，Git 忽略
```

### 本地服务准备

先准备本地 MySQL 与 Redis。默认地址分别为 `127.0.0.1:3306`、`127.0.0.1:6379`，MySQL 用户为 `root`，项目数据库为 `campus_date`。首次在 MySQL 中执行：

```sql
CREATE DATABASE IF NOT EXISTS campus_date
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```

用户表结构已经审阅确认，首次部署空数据库时手工执行建表脚本（已有表时不要重复执行）：

```bash
mysql -h 127.0.0.1 -u root -p campus_date < docs/sql/001-create-app-user.sql
```

应用启动和测试不会自动创建业务表。当前集成测试会连接本地服务，创建并清理自己的临时账号。

本地的 application-local.yml 直接填写本机连接信息及明文密码，该文件已被 Git 忽略，不上传远程。当前工作区已经配置好；首次克隆仓库时，复制开发环境配置为本地文件，再将其中的连接信息和密码替换为本机实际值：

```bash
cp src/main/resources/application-dev.yml src/main/resources/application-local.yml
```

本地调试可将应用包日志级别调整为 DEBUG。项目只使用两份 YAML，不使用 `.env` 或额外配置导入。

准备完成后运行测试与打包，测试默认选择 `local`：

```bash
./mvnw verify
```

开发启动：

```bash
SPRING_PROFILES_ACTIVE=local ./mvnw spring-boot:run
```

服务默认监听 8080，访问健康检查：

```bash
curl http://localhost:8080/api/actuator/health
```

预期返回 HTTP 200：

```json
{"status":"UP"}
```

健康检查包含 MySQL 与 Redis 的连通性，返回应用总体状态；只暴露 health 端点，不返回内部组件详情。

打包后独立运行：

```bash
./mvnw package
java -jar target/campus-date-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
```

通过环境变量覆盖端口：

```bash
SERVER_PORT=18080 java -jar target/campus-date-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
curl http://localhost:18080/api/actuator/health
```

在运行服务的终端按 `Ctrl+C` 停止应用。测试使用随机端口，不占用固定的 8080 端口。

### 环境配置

| 文件 | 职责 |
| --- | --- |
| `src/main/resources/application-local.yml` | 本机连接与明文密码，Git 忽略；包含 `/api` 和健康检查，应用包日志为 DEBUG |
| `src/main/resources/application-dev.yml` | 唯一上传远程的环境配置，密码使用占位符，应用包日志为 INFO |

工作区只保留以上两份 YAML，远程仓库只包含 dev，不提供公共 `application.yml`。启动时显式指定 `local` 或 `dev`。运行 dev 前设置 `MYSQL_PASSWORD`、`REDIS_PASSWORD` 环境变量，再执行：

```bash
SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
```

也可以在运行 JAR 时显式选择环境：

```bash
java -jar target/campus-date-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
```

环境切换不改变 `/api` 前缀或健康检查地址，`SERVER_PORT` 在两套环境中都可覆盖端口。dev 的主机、端口、数据库和用户名也可以通过 `MYSQL_HOST`、`MYSQL_PORT`、`MYSQL_DATABASE`、`MYSQL_USER`、`REDIS_HOST`、`REDIS_PORT`、`REDIS_DATABASE` 覆盖。

### MyBatis-Plus

使用适配 Spring Boot 3 的 `mybatis-plus-spring-boot3-starter`，不重复引入原生 MyBatis Starter。业务 Mapper 放在 `com.lukxo.campusdate` 下对应业务的 mapper 包，添加 `@Mapper` 即可自动发现。

两份环境配置显式启用下划线转驼峰，默认主键策略为 `ASSIGN_ID`，关闭 MP 启动横幅。ID 由应用生成，注册接口以字符串返回用户编号。数据库连接由只读查询测试验证，注册业务通过 UserEntity 与 UserMapper 操作已审阅创建的 app_user 表。

Java Mapper 和 SQL XML 分开存放：

```text
src/main/java/com/lukxo/campusdate/user/mapper/UserMapper.java
src/main/resources/mapper/user/UserMapper.xml
```

简单 CRUD 和单表条件查询使用 MyBatis-Plus；多表关联、复杂统计或复杂动态 SQL 写入 XML，Service 调用 Mapper 方法。XML 的 namespace 对应接口全限定名，语句 id 对应方法名；参数使用 `#{}` 绑定，多参数配合 `@Param`。

两份环境均配置 `mybatis-plus.mapper-locations: classpath*:/mapper/**/*.xml`。当前注册没有复杂 SQL，UserMapper.xml 仅声明 namespace，不重复编写基础 CRUD。

Windows 可使用 `mvnw.cmd verify` 等对应命令；当前实际验证环境为 macOS。

如果网络无法访问 Maven Central，可以为当前命令设置 Wrapper 分发镜像：

```bash
MVNW_REPOURL=https://maven.aliyun.com/repository/public ./mvnw verify
```

该变量只改变 Wrapper 的 Maven 分发下载地址；项目依赖镜像通过个人 `~/.m2/settings.xml` 配置，不提交个人配置或凭据。

## 接口通用基础

在两份环境 YAML 中设置应用上下文路径，统一所有应用接口前缀，无需单独编写 Java 配置类：

```yaml
server:
  servlet:
    context-path: /api
```

Controller 只声明应用内相对路径；例如声明 `/examples` 后，对外地址为 `/api/examples`，无需重复添加前缀。该路径只用于说明约定，项目未发布示例业务接口。健康检查对外地址为 `/api/actuator/health`。

业务接口显式返回 `ApiResponse<T>`，成功示例：

```json
{"code":0,"message":"操作成功","data":null}
```

响应工厂提供 `success(data)`、`success()`、`failure(errorCode)` 及带安全提示的失败响应。HTTP 状态与错误码分开表达，参数错误返回 400、业务冲突返回 409、应用系统异常返回 500。

- `common.api.ErrorCode`：集中定义错误码、中文提示、HTTP 状态与错误类别；新增业务错误在对应功能迭代中定义。
- `common.exception.BusinessException`：表达可预期的规则不满足，只接受业务类别错误枚举。
- `common.exception.SystemException`：在需要补充上下文的技术边界保留原始原因；未知异常也有单独的系统兜底处理。
- `common.exception.GlobalExceptionHandler`：统一处理应用和 Spring MVC 异常，保留 HTTP 状态及必要响应头。系统故障记录堆栈，对外使用安全提示。
- 请求体使用 `@Valid` 及 Jakarta 校验注解，约束提示使用中文。多个失败提示去重、排序后连接；非法 JSON 使用固定提示，不返回原始异常信息。

错误码和状态通过枚举或框架常量表达，遵守禁止魔法值规范。健康检查保持 `{"status":"UP"}`，不自动套用业务响应。

用于验证各类失败的演示 Controller 和请求对象仅存在于测试源码，不随应用发布。

## 学生注册

接口：`POST /api/users/register`，请求类型为 `application/json`。

```json
{
  "username": "student_demo",
  "studentNo": "00123456",
  "password": "ExamplePass123!",
  "confirmPassword": "ExamplePass123!"
}
```

用户名为 4～32 位字母、数字或下划线；学号为 1～32 位字母或数字，保留前导零。两者分别唯一，不区分大小写。
密码至少 8 个 Unicode 字符、UTF-8 编码不超过 72 字节，不能全为空白，两次输入必须原样一致，不自动去除空格。

成功返回 HTTP 200：

```json
{
  "code": 0,
  "message": "操作成功",
  "data": {
    "userId": "2137033143335059458",
    "username": "student_demo",
    "studentNo": "00123456"
  }
}
```

`userId` 使用字符串表示，避免前端整数精度损失。输入无效返回 HTTP 400；用户名被占用返回 409/40901，学号被占用返回 409/40902，无法细分的唯一冲突返回 409/40903。

数据库通过两个独立唯一索引保证并发唯一性，查询仅用于提前提供提示。注册成功不自动登录、不返回令牌，也不代表已通过学校身份核验。

密码使用 Spring Security Crypto 的 BCrypt 实现，计算强度为 10；当前不启用 Spring Security Web 过滤链。响应与日志不输出密码、确认密码或密码哈希；MyBatis SQL 参数日志已关闭，避免写入时泄漏哈希。

## 开发方式

- **SDD（规格驱动开发）**：先明确当前功能的业务规则与验收标准。
- **TDD（测试驱动开发）**：按“红—绿—重构”逐步实现业务行为。
- **Git 版本管理**：同步管理规格、测试和代码的演进。

完整开发约定见 [AGENTS.md](AGENTS.md)。

工程骨架文档：

- [架构与骨架规格](docs/specs/project-skeleton/spec.md)
- [实施计划](docs/specs/project-skeleton/plan.md)
- [测试与验收记录](docs/specs/project-skeleton/verification.md)

接口通用基础文档：

- [接口契约与异常分类规格](docs/specs/api-foundation/spec.md)
- [实施计划](docs/specs/api-foundation/plan.md)
- [测试与验收记录](docs/specs/api-foundation/verification.md)

接口前缀与环境配置文档：

- [规格](docs/specs/api-prefix-and-profiles/spec.md)
- [实施计划](docs/specs/api-prefix-and-profiles/plan.md)
- [测试与验收记录](docs/specs/api-prefix-and-profiles/verification.md)

学生注册文档：

- [注册规格](docs/specs/student-registration/spec.md)
- [已确认用户表结构](docs/specs/student-registration/schema-review.md)
- [实施计划](docs/specs/student-registration/plan.md)
- [测试与验收记录](docs/specs/student-registration/verification.md)

对象职责与代码注释的重构说明见[重构规格与验收](docs/specs/user-object-boundaries/spec.md)。

Service 接口与实现分离说明见[重构规格与验收](docs/specs/service-interface/spec.md)。

## 项目仓库

[lukxo-1/campus-date](https://github.com/lukxo-1/campus-date)
