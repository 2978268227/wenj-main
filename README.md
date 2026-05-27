# 基于 Java 的云端文件存储与共享系统

这是一个按需求文档实现的 Spring Boot 云端文件存储与共享系统。后端使用 Java、Spring Boot、Spring Data JPA 和 MySQL，文件实体保存到服务器本地磁盘；浏览器端使用静态 HTML/CSS/JavaScript。

## 功能

- 用户注册、密码登录、昵称修改、退出登录
- 普通用户和管理员角色区分
- 文件夹创建和目录浏览
- 文件上传、下载、重命名、软删除
- 生成分享链接、设置提取码和有效期、取消分享
- 公开分享链接下载，支持提取码校验和过期拦截
- 管理员查看所有用户、全站文件、存储使用统计

## 环境

- JDK 8 或更高版本
- Maven 3.8 或更高版本
- MySQL 8.0

当前工作区已放置临时 Maven：`.tools/apache-maven-3.9.9/bin/mvn.cmd`。

## 数据库

默认数据库配置在 `src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/file_db?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf8
    username: root
    password: 123456
file:
  upload-path: D:/fileStorage/
```

可以直接执行 `src/main/resources/schema.sql` 创建库表，也可以让 JPA 在首次启动时自动更新表结构。

## 运行

```powershell
.tools\apache-maven-3.9.9\bin\mvn.cmd spring-boot:run
```

启动后访问：

```text
http://localhost:8080/
```

如果只是本机演示、暂时没有 MySQL，可以使用内置 H2 的 `local` profile：

```powershell
java -jar target\cloud-file-system-1.0.0.jar --spring.profiles.active=local
```

## 测试

自动化测试使用 H2 内存数据库和 `target/test-storage/` 文件目录，不依赖本地 MySQL。

```powershell
.tools\apache-maven-3.9.9\bin\mvn.cmd test
```

## 打包

```powershell
.tools\apache-maven-3.9.9\bin\mvn.cmd clean package
```

生成文件：

```text
target/cloud-file-system-1.0.0.jar
```

## 接口概览

- `POST /api/users/register` 注册
- `POST /api/users/login` 登录
- `GET /api/users/me` 当前用户
- `PUT /api/users/me` 修改昵称
- `POST /api/folders` 新建文件夹
- `POST /api/files/upload` 上传文件
- `GET /api/files` 文件与文件夹列表
- `GET /api/files/{id}/download` 下载文件
- `PUT /api/files/{id}/rename` 重命名文件
- `DELETE /api/files/{id}` 删除文件
- `POST /api/shares` 创建分享
- `GET /api/shares` 我的分享列表
- `DELETE /api/shares/{id}` 取消分享
- `GET /api/public/shares/{token}/download?code=提取码` 分享下载
- `GET /api/admin/users` 管理员查看用户
- `GET /api/admin/files` 管理员查看全站文件
- `GET /api/admin/storage` 管理员查看存储统计
