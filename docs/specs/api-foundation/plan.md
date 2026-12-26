# 接口通用基础实施计划

> 执行方式：在当前会话内按步骤实施，先测试后实现，不并行分派任务。

**目标：** 实现已确认的统一响应、异常分类、参数校验和全局处理契约。

**架构：** 单模块单体。在 `common.api` 管理响应和错误枚举，在 `common.exception` 管理业务异常、系统异常与 MVC 全局处理。

**技术栈：** JDK 17、Spring Boot 3.5.16、Lombok、Jakarta Bean Validation、JUnit 5、真实 HTTP 测试。

## 全局约束

- 遵守 [spec.md](spec.md) 和根目录 [AGENTS.md](../../../AGENTS.md)。
- 健康检查保持原有协议，演示接口仅在测试源码存在。
- 禁止在实现中散落错误码、HTTP 数字或重复默认提示；采用错误枚举、框架常量和职责内常量。
- 在 `feat/api-foundation` 分支实施，完成验证后快进合入 main 并推送现有远程。
- 新类不存在时，测试首次可能出现编译阻塞；如实记录，然后仅补齐类型与签名，再观察可执行断言失败，不将编译错误当成行为红灯。

## 文件与接口

| 路径（Java 路径相对于 src/main/java/com/lukxo/campusdate） | 职责与接口 |
| --- | --- |
| `common/api/ErrorCode.java` | 枚举 code、message、HttpStatus、异常类别，提供 `fromHttpStatus(HttpStatusCode)` 框架映射 |
| `common/api/ApiResponse.java` | 只读泛型响应，提供 `success(T)`、`success()`、`failure(ErrorCode)`、`failure(ErrorCode, String)` |
| `common/exception/BusinessException.java` | `BusinessException(ErrorCode)`，仅接受业务类别错误码 |
| `common/exception/SystemException.java` | `SystemException(String, Throwable)`，保留内部上下文和原始 cause |
| `common/exception/GlobalExceptionHandler.java` | 基于 ResponseEntityExceptionHandler，处理三类应用异常，复用框架请求异常处理 |
| `pom.xml` | 接入 Spring Boot 管理版本的 validation starter |
| `src/test/java/com/lukxo/campusdate/common/api/ApiResponseTest.java` | 响应 JSON、null 字段、错误码和非法构造验收 |
| `src/test/java/com/lukxo/campusdate/common/exception/ExceptionTypeTest.java` | 业务分类限制、系统异常 cause 及上下文 |
| `src/test/java/com/lukxo/campusdate/common/exception/ApiFoundationHttpTest.java` | 随机端口真实 HTTP，测试内 Controller 与请求 DTO |
| `docs/specs/api-foundation/verification.md` | 实际红绿过程、命令、结果与限制 |

## 任务一：响应与错误码

- [x] 编写序列化契约测试，用独立的 JSON 字面量断言成功数据、无数据成功和失败结构：

```java
JsonNode actual = mapper.valueToTree(ApiResponse.success(Map.of("name", "示例")));
assertThat(actual).isEqualTo(mapper.readTree("""
        {"code":0,"message":"操作成功","data":{"name":"示例"}}
        """));
```

- [x] 执行 `./mvnw -B -ntp -Dtest=ApiResponseTest test`。需要时补齐最小签名以编译，再检查结构或字段断言确实失败。
- [x] 逐步实现枚举和响应工厂，只读字段使用 Lombok，显式保留 JSON null 字段；失败工厂拒绝成功枚举。
- [x] 运行同一测试，确认通过后再整理职责和命名。

## 任务二：异常分类

- [x] 先写业务异常错误码保留和非法类别拒绝测试；系统异常测试断言 `getCause()` 为原始对象、`getMessage()` 保留内部上下文。

```java
assertThatThrownBy(() -> new BusinessException(ErrorCode.SUCCESS))
        .isInstanceOf(IllegalArgumentException.class);
```

- [x] 执行 `./mvnw -B -ntp -Dtest=ExceptionTypeTest test`，观察明确的分类或 cause 断言失败。
- [x] 实现两个 RuntimeException 子类；业务异常显式校验类别，系统异常调用保留 cause 的父类构造方法。
- [x] 运行 `./mvnw -B -ntp -Dtest=ApiResponseTest,ExceptionTypeTest test`，通过后提交中文说明。

## 任务三：真实 HTTP 异常转换

- [x] 新建 `@SpringBootTest(webEnvironment = RANDOM_PORT)` 测试，以 `@TestConfiguration` 显式导入测试 Controller；不 Mock 异常处理器、HTTP 请求或序列化。
- [x] 先写业务冲突 HTTP 409 和响应体断言，观察未处理时实际返回 500。
- [x] 新建 `GlobalExceptionHandler`，使用 `@RestControllerAdvice` 和 `@ExceptionHandler` 处理业务异常，运行对应测试至绿。
- [x] 再写 SystemException 与未知异常测试，断言 HTTP 500、固定错误体及不泄漏消息；使用真实日志 Appender 验证 ERROR 日志和 Throwable，不 Mock logger。
- [x] 为两条系统异常路径分别观察失败、实现、转绿。只有处理边界记录堆栈。

## 任务四：参数与协议错误

- [x] 引入 `spring-boot-starter-validation`，创建只在测试中使用的 `@Valid @RequestBody` DTO，覆盖合法数据、单约束失败、多约束重复提示。
- [x] 先写字段校验测试，观察当前响应结构失败，再覆盖 `handleMethodArgumentNotValid`，将安全提示去重、排序、使用具名分隔符连接。
- [x] 参数化测试覆盖缺失请求体、非法 JSON、类型错误；先红后通过 `handleHttpMessageNotReadable` 转为固定格式提示。
- [x] 添加 404、405、415 以及其他框架 4xx 的 HTTP 测试，断言 405 的 Allow 和 415 的 Accept；框架返回的请求异常通过 `handleExceptionInternal` 按枚举映射，保留响应头。
- [x] 添加测试保证健康检查原有结构、仅返回固定协议字段，未知业务路径仍为 404。
- [x] 执行 `./mvnw -B -ntp verify`，检查所有测试与原骨架测试通过后提交。

## 任务五：交付验证

- [x] 对照 API-01 至 API-12 检查测试覆盖，检查常量、异常分类和日志脱敏边界。
- [x] 执行 `./mvnw -B -ntp clean verify`，读取 Surefire 汇总，不只依赖命令退出码。
- [x] 检查 JAR 包目录：包含五个通用类、不包含测试演示 Controller 和 DTO、不包含 Lombok。
- [x] 独立启动 JAR，通过 HTTP 检查健康响应、404 统一结构和演示接口不存在，关闭本次启动进程。
- [x] 更新 README 使用说明、规格状态与验证记录，执行 `git diff --check` 后提交。
- [x] 检查远程没有并行修改，快进合入 main 并推送，核对工作区干净且本地与远程提交一致。
