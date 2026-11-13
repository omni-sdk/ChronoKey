# ChronoKey

离线优先的 Android 凭据管理器：TOTP 验证码 + Passkey 元信息。生成验证码完全离线，Passkey 私钥由系统托管。

## 功能

### TOTP
- 摄像头扫码添加，仅识别 `otpauth://totp`
- 手动录入，Base32 校验，可选周期 / 位数 / 算法
- 列表 30 秒倒计时自动刷新
- 点击复制（可配置自动清理），长按菜单：复制 / 编辑 / 启停 / 删除
- 全局搜索：发行方、账号、标签
- 启用 / 禁用、自定义标签

### Passkey（Android 14+）
- 基于 Android CredentialManager 发起注册与认证
- 私钥由系统 CredentialManager / Keystore 托管，不落 App 数据库
- 仅保存元信息：RP、账号、credentialId、创建与最后使用时间
- 与 TOTP 同列表展示，钥匙图标区分
- 编译开关 `PASSKEY_ENABLED` 可整体关闭，打纯 TOTP 包

### 安全与体验
- Room 持久化，secret 字段 AES-GCM 加密，密钥在 Android Keystore
- 数据库迁移显式执行，迁移前快照，失败回滚，禁止升级删库
- 应用锁：指纹 / 人脸 / 设备凭据，切后台 30 秒自动锁定
- 剪贴板定时清理
- 本地日志面板，不记录密钥与验证码
- 加密备份导出 / 导入，冲突逐项选择，不静默覆盖

## 技术栈

| 模块 | 组件 |
| ---- | ---- |
| 语言 | Kotlin 2.0.21 |
| UI | Jetpack Compose + Material3 |
| 路由 | Navigation Compose |
| 相机 | CameraX 1.3.4 |
| 二维码 | ML Kit Barcode Scanning 17.3.0 |
| 数据库 | Room 2.6.1（KSP），schema v2 |
| 加密 | Android Keystore AES-GCM；备份 PBKDF2 + AES-256-GCM |
| 生物识别 | androidx.biometric 1.1.0 |
| 通行密钥 | androidx.credentials 1.3.0 |
| 构建 | AGP 8.7.2 + Gradle 8.10.2 + JDK 17 目标 |

## 目录结构

```
ChronoKey/
├── app/src/main/java/com/chronokey/
│   ├── data/
│   │   ├── TotpRepository.kt
│   │   ├── PasskeyRepository.kt
│   │   ├── backup/          备份编解码与加解密
│   │   └── local/           Room 实体、DAO、迁移、快照、Keystore
│   ├── domain/              TOTP 引擎、otpauth 解析与二维码分流
│   ├── passkey/             可用性判定、CredentialManager 协调、响应解析
│   ├── security/            应用锁、设置存储
│   ├── ui/                  ViewModel、页面、组件、主题、导航
│   └── util/                本地日志
├── release/                 发布 APK 与说明
├── docs/                    架构与构建文档
└── gradle/                  wrapper 配置
```

## 构建

```bat
set "JAVA_HOME=D:\env\jdk-21.0.5+11"
set "PATH=%JAVA_HOME%\bin;%PATH%"
gradle :app:assembleDebug --no-daemon
gradle :app:assembleRelease --no-daemon
```

`local.properties` 指定 SDK 路径；`keystore.properties` 指定 release 签名，二者均不提交。

## 版本与迁移

| 版本 | schema | 说明 |
| --- | --- | --- |
| 1.0.0 | v1 | 初始版本 |
| 1.1.0 | v2 | 新增启停、标签、Passkey 元信息、应用锁、备份 |

升级使用同一签名密钥，首次启动执行 `MIGRATION_1_2`，迁移前快照至 `filesDir/migration_backup`，失败回滚并提示。

## 已知限制

- Passkey 需要 Android 14+，低版本隐藏入口
- 跨设备 caBLE 扫码注册由系统凭据服务接管，本版本未自研 CTAP2/caBLE 传输层
- 不支持 USB/NFC 硬件安全密钥（YubiKey）
- 备份仅含 TOTP 密文与 Passkey 元信息，不含 Passkey 私钥
- compileSdk 36 下 AGP 8.7.2 有兼容性警告

## 下载

- https://gitee.com/omni-kit/chrono-key/releases
- https://gitcode.com/omni-kit/ChronoKey