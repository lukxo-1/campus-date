# Service 接口与实现分离重构

状态：已按用户要求完成接口与实现类分离，回归测试通过。

## 结构约定

- `user.service.RegistrationService` 改为业务接口，只声明注册用例及中文契约注释。
- `user.service.impl.RegistrationServiceImpl` 实现该接口，保留注册流程、密码编码和唯一冲突处理，使用 `@Service` 注册为 Spring Bean。
- Controller 通过构造方法依赖 Service 接口，不导入实现类。
- 单元测试通过接口调用业务，使用实现类构造被测对象；真实 HTTP 测试继续验证 Spring 注入和接口行为。
- 后续业务 Service 使用相同结构，业务接口不强制继承 MyBatis-Plus IService，不为分层额外暴露通用 CRUD。

## 验证与边界

本轮是保持行为的重构，不修改请求响应、错误码、数据库结构或密码规则，不新增业务功能。
先运行既有测试建立基线，再拆分类型并执行 clean verify；保留用户原有修改与本地配置。

## 实际结果

- 2026-12-27，重构前执行 `./mvnw -B -ntp test`：85 个测试通过。
- 拆分后执行 `./mvnw -B -ntp clean verify`：85 个测试、0 个失败、0 个错误、0 个跳过，打包成功。
- 真实 HTTP 测试验证 Spring 能通过接口注入实现类，注册、校验、并发唯一性和异常处理均保持原有行为。
- 单元测试变量保留 RegistrationService 接口类型，构造 RegistrationServiceImpl 进行验证。
- 项目规范已约定后续 Service 接口放 service 包，实现类放 service.impl 包，Controller 依赖接口。
