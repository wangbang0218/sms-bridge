# SMS Bridge

将 Android 手机收到的短信实时转发到邮箱。基于 SMTP 协议，支持任意邮箱服务商，配置一次即可无人值守运行。

## 功能

- 监听手机收到的所有短信，实时通过 SMTP 转发到指定邮箱
- 支持一键开启/关闭转发
- SMTP 配置加密存储（Android Keystore 硬件加密）
- 断网自动重试（WorkManager 指数退避）
- 纯本机运行，不上传任何数据到第三方服务器

## 系统要求

- Android 11+（API 30+）
- 一个支持 SMTP 的邮箱账号（163、QQ、Gmail 等）

## 构建

```bash
# Debug
ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleDebug

# Release（需先生成签名密钥）
keytool -genkeypair -v -keystore sms-bridge.jks \
  -alias sms-bridge -keyalg RSA -keysize 2048 -validity 10000
ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleRelease
```

APK 输出在 `app/build/outputs/apk/`。

## 安装

```bash
adb install app/build/outputs/apk/release/app-release.apk
adb shell pm grant com.example.smsbridge android.permission.RECEIVE_SMS
adb shell pm grant com.example.smsbridge android.permission.READ_SMS
```

首次启动时 APP 会自动申请权限。

## 配置

以 163 邮箱为例：

1. 登录 mail.163.com → 设置 → POP3/SMTP/IMAP → 开启 SMTP 服务，获取授权码
2. 在 APP 中填写：
   - SMTP 服务器：`smtp.163.com`
   - 端口：`465`
   - 邮箱账号：`your_account@163.com`
   - 授权码：刚才获取的授权码（非登录密码）
   - 目标邮箱：接收短信转发的邮箱地址
3. 点击「测试发送」验证配置
4. 打开转发开关

## 架构

```
SMS 到达 → SmsReceiver（解析 PDU，检查开关）
         → WorkManager（OneTimeWorkRequest，失败自动重试）
         → ForwardSmsWorker（读取加密配置，拼装邮件）
         → SmtpSender（Jakarta Mail，SSL 直连 465 端口，AUTH LOGIN）
         → 目标邮箱
```

- **语言**：Kotlin
- **UI**：Jetpack Compose + Material 3
- **后台任务**：WorkManager（CoroutineWorker）
- **配置存储**：EncryptedSharedPreferences（AES-256-GCM）
- **邮件发送**：Jakarta Mail 2.0（com.sun.mail:jakarta.mail）

## 依赖

| 库 | 用途 |
|---|---|
| Jetpack Compose + Material 3 | UI |
| WorkManager | 后台邮件发送队列 |
| EncryptedSharedPreferences | SMTP 凭据加密存储 |
| Jakarta Mail | SMTP 邮件发送 |

## License

MIT
