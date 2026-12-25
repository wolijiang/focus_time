# FocusTime

邮箱注册登录服务。设计文档见 [docs/邮箱注册登录设计文档.md](docs/邮箱注册登录设计文档.md)。

相关文档：[环境变量配置指南](docs/环境变量配置指南.md) · [云服务器部署指南](docs/云服务器部署指南.md)

技术栈：Java 21 · Spring Boot 3.3 · MyBatis-Plus · MySQL 8 · JWT · BCrypt

## 快速开始

### 1. 初始化数据库

```bash
mysql -u root -p < sql/schema.sql
```

### 2. 配置环境变量

详细步骤（含密钥生成、QQ/163 授权码获取、IDEA 运行配置说明）见 [docs/环境变量配置指南.md](docs/环境变量配置指南.md)。

| 变量 | 必填 | 说明 |
|------|------|------|
| `JWT_SECRET` | ✅ | ≥32 字节随机串，例如 `openssl rand -base64 48` 生成 |
| `DB_USER` | 否（默认 root） | MySQL 用户名 |
| `DB_PASSWORD` | 建议 | MySQL 密码 |
| `MAIL_USERNAME` | 发信必填 | 发件邮箱，如 `xxx@qq.com` |
| `MAIL_AUTH_CODE` | 发信必填 | SMTP **授权码**（QQ 邮箱：设置→账号→开启 SMTP 服务获取），不是邮箱登录密码 |
| `MAIL_HOST` / `MAIL_PORT` | 否 | 默认 `smtp.qq.com:465`（SSL） |

PowerShell 示例：

```powershell
$env:JWT_SECRET = "替换为至少32字节的随机字符串"
$env:DB_PASSWORD = "你的MySQL密码"
$env:MAIL_USERNAME = "xxx@qq.com"
$env:MAIL_AUTH_CODE = "SMTP授权码"
```

### 3. 运行

```bash
mvn spring-boot:run
```

服务监听 `http://localhost:8080`。

### 4. 接口速览

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/auth/email/send-code` | 发送验证码 `{email, scene: REGISTER\|RESET_PWD}` |
| POST | `/api/auth/register` | 注册 `{email, password, code, nickname?}`，成功即登录 |
| POST | `/api/auth/login` | 登录 `{email, password}` |
| POST | `/api/auth/refresh` | 刷新 `{refreshToken}`，旧 token 作废 |
| POST | `/api/auth/password/reset` | 重置密码 `{email, code, newPassword}` |
| GET | `/api/users/me` | 当前用户，需 `Authorization: Bearer <accessToken>` |

注册示例：

```bash
# 1) 发验证码（去邮箱查收）
curl -X POST http://localhost:8080/api/auth/email/send-code \
  -H "Content-Type: application/json" \
  -d '{"email":"you@example.com","scene":"REGISTER"}'

# 2) 注册
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"you@example.com","password":"Abc12345!","code":"邮箱收到的6位验证码"}'
```

统一响应：`{"code":0,"message":"ok","data":{...}}`，业务错误码见设计文档 §4.7。

## 测试

```bash
mvn test
```

单元测试覆盖 JWT 签发/过期/篡改、登录防爆破锁定、验证码频控/过期/错误次数/并发重放，无需数据库。

## 目录结构

```
src/main/java/com/focustime
├── config/      # BCrypt、拦截器注册、异步线程池
├── controller/  # AuthController, UserController
├── service/     # 认证、验证码、令牌、邮件、登录防爆破
├── mapper/      # MyBatis-Plus Mapper
├── entity/      # user / email_verification_code / refresh_token
├── dto/         # 请求校验 + 响应对象
├── security/    # JwtUtil, AuthInterceptor, UserContext
├── common/      # 统一响应、错误码、全局异常
└── task/        # 过期验证码定时清理
```

## 安全注意

- `JWT_SECRET`、SMTP 授权码、数据库密码一律走环境变量，不要写进代码或提交到 git。
- 生产环境务必启用 HTTPS，并将 SMTP 直发替换为邮件服务商 API（防垃圾箱/频率限制）。
- 多实例部署时，将 `LoginAttemptService` 的内存计数替换为 Redis 实现。