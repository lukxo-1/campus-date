# 校园有约（campus-date）

面向体育场馆、实验室等校园公共资源的预约与调度平台。

项目采用增量迭代、渐进明细和及时设计的方式，按功能纵向切片推进。具体功能在对应迭代中讨论、定义规格并实现。

## 当前进度

已建立最小后端工程：应用启动入口、健康检查、真实 HTTP 测试和 Maven Wrapper。

已实现接口通用基础：统一响应、集中错误码、业务异常、系统异常、全局异常处理及请求体参数校验。

采用单体应用、单 Maven 模块、按业务分包的结构。业务包在开发对应功能时创建，包内按需划分 Controller、Service、Mapper 和数据对象。

## 技术基线

| 组件 | 版本或用途 |
| --- | --- |
| Java | JDK 17 |
| Spring Boot | 3.5.16，使用 Spring MVC |
| Maven | 3.9.11，由 Maven Wrapper 固定 |
| Actuator | 健康检查 |
| Validation | 使用 Spring Boot 管理的 Jakarta Bean Validation 实现，校验请求体参数 |
| Lombok | 使用 Spring Boot 管理的版本，编译期简化样板代码，不打入可执行 JAR |
| Hutool | 5.8.48，提供按需使用的通用工具 |
| JUnit 5 / Spring Boot Test | 随机端口的真实 HTTP 测试 |

MySQL、Redis/Redisson 与消息队列将随具体功能按需接入，当前构建与启动无需运行这些服务。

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

运行测试并打包：

```bash
./mvnw verify
```

开发启动：

```bash
./mvnw spring-boot:run
```

服务默认监听 8080，访问健康检查：

```bash
curl http://localhost:8080/actuator/health
```

预期返回 HTTP 200：

```json
{"status":"UP"}
```

该检查仅表示当前应用的健康状态；只暴露 health 端点，不返回内部组件详情。

打包后独立运行：

```bash
./mvnw package
java -jar target/campus-date-0.0.1-SNAPSHOT.jar
```

通过环境变量覆盖端口：

```bash
SERVER_PORT=18080 java -jar target/campus-date-0.0.1-SNAPSHOT.jar
curl http://localhost:18080/actuator/health
```

在运行服务的终端按 `Ctrl+C` 停止应用。测试使用随机端口，不占用固定的 8080 端口。

Windows 可使用 `mvnw.cmd verify` 等对应命令；当前实际验证环境为 macOS。

如果网络无法访问 Maven Central，可以为当前命令设置 Wrapper 分发镜像：

```bash
MVNW_REPOURL=https://maven.aliyun.com/repository/public ./mvnw verify
```

该变量只改变 Wrapper 的 Maven 分发下载地址；项目依赖镜像通过个人 `~/.m2/settings.xml` 配置，不提交个人配置或凭据。

## 接口通用基础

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

## 项目仓库

[lukxo-1/campus-date](https://github.com/lukxo-1/campus-date)
