# ChronoKey

离线优先的 Android 凭据管理器：OTP 全家桶 + 统一凭据台账。所有敏感字段本地加密，无网络依赖。

## 功能

### OTP 全家桶
- TOTP（RFC 6238）：30 秒倒计时自动刷新，支持 SHA1/SHA256/SHA512、6/8 位
- HOTP（RFC 4226）：持久化计数器，手动步进防重复消耗
- Steam Guard：Steam 字符集 5 位码
- 扫码添加：识别 otpauth 二维码
- 手动录入：类型、发行方、账号、密钥、周期、位数、算法、初始计数器、标签
- 点击复制（可配置自动清理时长），长按菜单：复制 / 编辑 / 启停 / 删除
- 隐藏验证码开关：开启后列表显示掩码，防窥屏；复制仍取真实值

### 统一凭据台账
| 类型 | 图标 | 说明 |
| --- | --- | --- |
| TOTP / HOTP / Steam | 验证码卡片 | 本地可计算 |
| Passkey | 钥匙 | 元信息台账，私钥由系统托管 |
| SSH-FIDO | 终端 | OpenSSH sk 公钥存档，不生成私钥 |
| 硬件密钥 | USB | YubiKey 等实体密钥台账，含恢复码与轮换提醒 |

- 全局搜索：名称、账号、标签
- 标签归类、启用/禁用
- Passkey 详情页：元信息 + 二维码图 + 原始文本 + 复制

### 备份与迁移
- 加密备份包：PBKDF2-HMAC-SHA256(12 万次) + AES-256-GCM
- 覆盖全部四类数据，不含任何私钥
- 导入冲突逐项选择：保留旧 / 使用新 / 两者都保留
- 数据库显式迁移，迁移前自动快照，失败回滚，禁止升级删库

### 安全与体验
- secret 字段 AES-GCM 加密，密钥在 Android Keystore
- 应用锁：指纹 / 人脸 / 设备凭据，切后台 30 秒自动锁定
- 剪贴板定时自动清理，时长可调（10–120 秒）
- 本地日志面板，不记录密钥与验证码
- 主题：跟随系统 / 浅色 / 深色，**切换即时生效**

### 健康检查
- 同一发行方只有 1 条 OTP → 提示配置备用
- 超过 180 天未使用 → 提示
- 硬件密钥到期 → 轮换提醒
- 硬件密钥标记丢失 → 高危提示

## 技术栈

| 模块 | 组件 |
| --- | --- |
| 语言 | Kotlin 2.0.21 |
| UI | Jetpack Compose + Material3 |
| 路由 | Navigation Compose |
| 相机 | CameraX 1.3.4 |
| 二维码 | ML Kit Barcode 17.3.0 + ZXing core 3.5.3 |
| 数据库 | Room 2.6.1（KSP），schema v5 |
| 加密 | Android Keystore AES-GCM；备份 PBKDF2 + AES-256-GCM |
| 生物识别 | androidx.biometric 1.1.0 |
| 通行密钥 | androidx.credentials 1.3.0 |
| 构建 | AGP 8.7.2 + Gradle 8.10.2 + JDK 17 目标 |

## 数据库结构（v5）

| 表 | 用途 |
| --- | --- |
| totp_items | OTP 凭据（TOTP/HOTP/STEAM），secret 为密文 |
| passkey_items | Passkey 元信息 + 原始二维码内容 |
| ssh_fido_items | SSH-FIDO 公钥与策略 |
| hw_key_items | 硬件密钥台账 |

迁移链：v1 → v2 → v3 → v4 → v5，全部显式、幂等、带快照。

## 构建

```bat
set "JAVA_HOME=D:\env\jdk-21.0.5+11"
set "PATH=%JAVA_HOME%\bin;%PATH%"
gradle :app:assembleDebug --no-daemon
gradle :app:assembleRelease --no-daemon
```

`local.properties` 指定 SDK 路径；`keystore.properties` 指定 release 签名，二者均不提交。

## 版本历史

| 版本 | versionCode | schema | 内容 |
| --- | --- | --- | --- |
| 1.0.0 | 1 | v1 | 基础 TOTP |
| 1.1.0 | 2 | v2 | 应用锁、加密备份、启停标签搜索、Passkey 元信息 |
| 1.2.0 | 3 | v4 | 通行密钥扫码登记、详情页二维码与原文 |
| 1.3.0 | 4 | v5 | OTP 全家桶、SSH-FIDO、硬件台账、健康检查、主题 |
| 1.3.1 | 5 | v5 | 主题实时切换、验证码隐藏开关、剪贴板时长可调 |

## 能力边界

- Passkey：本应用做台账登记，认证由 Android 系统凭据服务完成，不接触私钥
- SSH-FIDO：仅存档公钥，不生成密钥对
- 硬件密钥：仅台账管理，不参与签名
- 不支持：FIDO2 自建认证器、WebDAV 同步、PGP、Web3

## 下载

- https://gitee.com/omni-kit/chrono-key/releases
- https://gitcode.com/omni-kit/ChronoKey