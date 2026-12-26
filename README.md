# 校园有约（campus-date）

面向体育场馆、实验室等校园公共资源的预约与调度平台。

项目采用增量迭代、渐进明细和及时设计的方式，按功能纵向切片推进。具体功能在对应迭代中讨论、定义规格并实现。

## 当前进度

已建立最小后端工程：应用启动入口、健康检查、真实 HTTP 测试和 Maven Wrapper。

采用单体应用、单 Maven 模块、按业务分包的结构。业务包在开发对应功能时创建，包内按需划分 Controller、Service、Mapper 和数据对象。

## 技术基线

| 组件 | 版本或用途 |
| --- | --- |
| Java | JDK 17 |
| Spring Boot | 3.5.16，使用 Spring MVC |
| Maven | 3.9.11，由 Maven Wrapper 固定 |
| Actuator | 健康检查 |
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

## 开发方式

- **SDD（规格驱动开发）**：先明确当前功能的业务规则与验收标准。
- **TDD（测试驱动开发）**：按“红—绿—重构”逐步实现业务行为。
- **Git 版本管理**：同步管理规格、测试和代码的演进。

完整开发约定见 [AGENTS.md](AGENTS.md)。

本轮工程文档：

- [架构与骨架规格](docs/specs/project-skeleton/spec.md)
- [实施计划](docs/specs/project-skeleton/plan.md)
- [测试与验收记录](docs/specs/project-skeleton/verification.md)

## 项目仓库

[lukxo-1/campus-date](https://github.com/lukxo-1/campus-date)
