# ChronoKey 发布包

## v1.3.1（当前）

- 文件：ChronoKey-v1.3.1.apk
- 大小：36,860,367 bytes
- 包名：com.chronokey
- versionCode：5
- versionName：1.3.1
- minSdk：24（Android 7.0）
- targetSdk：36
- 签名：release 正式签名（与历史版本同一密钥库）
- 签名证书 SHA-256：11374dfb05a95d99001c0e527f1c1330f0bab1552dc0e24ab1bf290542faddf1
- APK SHA-256：ba60aa86621eef0e20bb7d8b3f4a91007a6c645c30f85615036e23392b0e8321

### v1.3.1 变更

主题实时切换：
- ThemeStore 改为 StateFlow 驱动，MainActivity 订阅后重组
- 跟随系统 / 浅色 / 深色三档切换立即生效，无需重启
- 实测背景色：深色 (17,20,14)、浅色 (247,251,241)

验证码显示：
- 默认显示实际数字，与旧版行为一致
- 新增「隐藏验证码」开关，开启后列表显示掩码防窥屏
- 点击卡片仍复制真实验证码，不受隐藏影响

剪贴板：
- 清理时长由固定 30 秒改为可调滑块，范围 10–120 秒

### 数据库

schema 保持 v5，无结构变更。升级不需要迁移，数据原样保留。

### 升级说明

与历史版本同一签名密钥，可直接覆盖安装。

## v1.3.0（历史）

- versionCode：4，schema v5
- OTP 全家桶（TOTP/HOTP/Steam）
- SSH-FIDO 与硬件密钥台账
- 健康检查、主题三档（需重启生效）

## v1.2.0（历史）

- versionCode：3，schema v4
- 通行密钥扫码登记、详情页二维码与原文查看

## v1.1.0（历史）

- versionCode：2，schema v2
- 应用锁、加密备份、TOTP 启停标签搜索、Passkey 元信息

## v1.0.0（历史）

- versionCode：1，schema v1
- 基础 TOTP：扫码、手动录入、列表、复制、删除