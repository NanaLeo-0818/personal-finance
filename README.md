# 个人收支管理系统

Java 17 · Spring Boot 4.1.2 · MyBatis Starter 4.1.0 · MySQL · Thymeleaf · ECharts。

## 功能

- 注册、登录、退出、修改密码。密码使用 BCrypt 哈希；Session 登录拦截与表单 CSRF 校验。
- 125 项常用分类、自定义分类、批量添加、改名和删除。所有数据按当前用户隔离。
- 收支账单新增、查看、编辑、删除；按月份、收支类型和分类筛选；按月导出 UTF-8 CSV。
- 分类月度预算、已用比例、接近预算与超支提醒。
- 每月固定收支规则，可暂停或删除。到期后访问账单、统计或固定收支页时生成当月记录；每条规则每月只生成一次。若程序关闭，重新打开后访问这些页面会补生成**当月**已到期记录，不回填以前月份。31 日按该月最后一天计算。
- 月度收入、支出、结余、与上月差额；每日收支曲线和消费分类占比、排行。

## 本地运行

1. 用 IDEA 打开 `pom.xml`，使用 Java 17。
2. 确认 MySQL 中已有名为 `personal_finance` 的数据库。项目启动时会执行 `src/main/resources/db/schema.sql`，创建缺少的表；不会删除现有表或数据。
3. 在 IDEA 运行配置的环境变量中设置 `DB_PASSWORD`。用户名不是 `root` 时再设置 `DB_USERNAME`。不要把数据库密码写进 Git 或截图。
4. 运行 `PersonalFinanceApplication`，访问 `http://localhost:8080/login`。

完整的 MySQL 建表文件是 `database/schema.sql`。若你或队友已经建立了同名表，`CREATE TABLE IF NOT EXISTS` **不会修改旧表结构**。先核对现有表是否有本版本要求的字段和外键；结构不同时不要删除旧表，应先协商迁移。

## 关键数据约定

- Session 中 `userId` 为 `Long`，`username` 用于显示。
- 类型只有 `INCOME`、`EXPENSE`；金额用 `BigDecimal` 和 MySQL `DECIMAL(12,2)`。
- 账单保存时校验分类属于当前用户且类型一致。分类被账单、预算或固定收支使用时不允许删除。
- `records.category_id` 外键使用 `RESTRICT`，避免删除已被账单使用的分类。
- 所有新增 POST 表单都带 `_csrf`，取值为 `${session.csrfToken}`。

## 自查

注册 → 登录 → 添加分类 → 记一笔支出 → 设置该分类预算 → 在统计页看超支提醒 → 设置每月固定收支 → 查看账单是否只生成一次 → 导出 CSV → 修改密码。用第二个账号确认看不到第一个账号的数据。

运行 `mvnw.cmd test` 可执行项目测试；测试使用独立的 H2 内存数据库，不连接你的 MySQL。

项目内置 ECharts 5.6.0，其许可文本见 `third-party/echarts-LICENSE.txt`。
