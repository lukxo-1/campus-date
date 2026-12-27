# Mapper XML 目录与加载约定

状态：已完成配置和目录建立，现有测试全部通过。

- Java Mapper 按业务放在 `src/main/java` 对应 mapper 包；SQL XML 放在 `src/main/resources/mapper/<业务>/`。
- 当前建立 `mapper/user/UserMapper.xml`，namespace 对应 UserMapper 接口，不编造尚未需要的复杂 SQL。
- local 与 dev 都显式配置 mapper-locations，简单操作继续使用 MyBatis-Plus，复杂 SQL 通过 XML 方法声明维护。
- XML 语句 id 与接口方法名相同，多参数用 @Param 命名，使用参数绑定，不在 Service 拼接 SQL。
- 本轮只有资源布局、配置和注释变更，使用既有注册和数据库集成测试验证无回归，不新增重复实现的测试。

## 验收结果

2026-12-27 执行 `./mvnw -B -ntp clean verify`：85 个测试通过，0 个失败、0 个错误、0 个跳过，打包成功。
检查 JAR 包中 mapper/user/UserMapper.xml 已包含，namespace 与 Java 接口一致。local 配置仍只保留本机，提交中不包含用户已有修改。
