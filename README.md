# 干货铺｜知识分享社区

Web 课程期末项目 · 命题 5（E）

用户可以发布教程、搜索文章、评论、点赞、收藏、关注作者、发送私信和参与问答。管理员可以审核文章、处理举报、管理分类及备份数据。

## 项目结构

| 路径 | 作用 |
| --- | --- |
| `pom.xml` | Maven 依赖与 Java 构建配置 |
| `src/main/java/com/pena/community/CommunityApplication.java` | Spring Boot 启动入口 |
| `config/` | 登录权限、请求安全和界面语言 |
| `controller/` | 接收网页请求，处理注册、文章、问答和个人中心等操作 |
| `service/` | 用户、媒体、演示数据及本地备份等业务逻辑 |
| `entity/`、`repository/` | 数据实体和数据库访问接口 |
| `src/main/resources/templates/` | 服务端渲染的 HTML 页面 |
| `src/main/resources/static/` | 样式及浏览器脚本 |
| `src/main/resources/schema.sql`、`community.sql` | 初始化数据库表和关联关系 |
| `src/main/resources/messages*.properties` | 多语言界面文字 |
| `src/main/resources/library.txt`、`translations.txt`、`photographs/` | 示例文章、译文及配图 |
| `src/test/` | 自动化测试 |
| `Exam/Guide-ZH.md`、`Exam/Defense-ZH.pdf` | 中文操作指南与答辩材料 |
| `Dockerfile`、`docker-start.sh`、`render.yaml` | 容器构建、启动和云端部署配置 |

表中的 Java 子目录均位于 `src/main/java/com/pena/community/` 下。以阅读文章为例，浏览器请求文章详情，控制器读取文章和评论数据，模板将数据渲染为网页。登录后可发表评论，再刷新页面查看结果。

## 在线演示

容器使用 render 配置，默认显示中文。请注册临时账号，使用独立的测试密码，勿提交隐私信息。可搜索文章、打开详情、收藏并在个人中心查看收藏。在线演示使用独立的 H2 内存数据库，服务重启后恢复示例数据。下方本地演示账号仅适用于本机。

## 本地运行

需要 JDK 17 或更高版本，以及 Maven 3.6.3 或更高版本。首次构建需要联网下载依赖。在项目根目录运行以下命令。

```shell
mvn clean package
java -jar target/knowledge-community-1.0.0.jar --spring.profiles.active=demo
```

Windows 用户构建完成后也可以双击 Start.cmd。打开 [中文首页](http://127.0.0.1:8081/?lang=zh)。按 Ctrl+C 停止服务。演示服务仅监听本机地址，页面支持中文、土库曼语、英语和俄语。

| 演示身份 | 邮箱 | 演示密码 |
|---|---|---|
| 学生 | student@demo.test | WebDemo2027! |
| 管理员 | admin@demo.test | WebDemo2027! |

以上账号仅供本地演示。请勿存储真实个人信息或对外开放演示服务。首次启动时，空演示库自动生成 12 个虚构账号、100 篇配图文章（教育、科学、技术、世界知识和其他各 20 篇）、两套测验以及问答示例。重新启动时保留操作记录。数据文件位于 data/exam-demo-zh.mv.db，备份位于 backups/demo，均不提交至 GitHub。

## 课堂演示

1. 搜索“网页”，打开文章，演示评论与收藏。
2. 在两个独立浏览器会话中分别登录学生和管理员账号。学生提问，管理员回答，学生采纳回答。
3. 完成 Web 基础测验。在个人中心查看成绩，正确率达到 70% 时下载 PDF 学习证书。
4. 查看积分榜与分类图表。每篇已发布文章计 10 分，每个他人点赞计 2 分，回答每个不同问题计 5 分，每项测验首次通过计 20 分。

## 技术实现

前端使用 Thymeleaf、HTML、CSS 和 JavaScript。后端使用 Spring Boot、Spring Security、JDBC 和 JPA。H2 数据表定义在 src/main/resources/schema.sql 和 community.sql。运行 `mvn test` 执行自动化测试。

[答辩讲稿](Exam/Guide-ZH.md) · [演示文稿 PDF](Exam/Defense-ZH.pdf) · [PowerPoint](Exam/Defense-ZH.pptx) · [系统架构与数据库关系](Exam/Diagrams-ZH.pdf)
