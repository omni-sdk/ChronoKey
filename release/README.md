# ChronoKey 发布包

## v1.2.0（当前）

- 文件：ChronoKey-v1.2.0.apk
- 包名：com.chronokey
- versionCode：3
- versionName：1.2.0
- minSdk：24（Android 7.0）
- targetSdk：36
- 签名：release 正式签名（与 v1.0.0 / v1.1.0 同一密钥库）
- 签名证书 SHA-256：11374dfb05a95d99001c0e527f1c1330f0bab1552dc0e24ab1bf290542faddf1
- APK SHA-256：29f0e306d2f15e1f9df5d32948b7dc1728d287770cadb002c0b2886553766ad0

### v1.2.0 变更

- 数据库 schema v3 → v4：passkey_items 增加 rawPayload，保存二维码原始文本
- 扫码分流修正：识别 `FIDO:/` 前缀（GitHub / Chrome 跨设备混合传输码）
- 通行密钥扫码支持登记到台账：填写站点、账号、标签后入库
- Passkey 条目区分来源：SYSTEM（系统凭据）/ SCAN_LOG（扫码登记）
- 新增通行密钥详情页：展示元信息、二维码图、原始文本，支持一键复制原文
- 新增二维码渲染组件（ZXing core），长文本自动降级纠错等级

### 关于通行密钥扫码的定位说明

GitHub 等站点的 `FIDO:/` 二维码是 **跨设备 caBLE 混合传输码**，作用是在电脑浏览器发起注册时让手机作为认证器，由 Android 系统凭据服务（Credential Manager 混合传输）接管完成配对与私钥生成。

- 该二维码本身是一次性会话握手数据，不含站点、账号、私钥
- 本应用不参与系统 FIDO 认证流程，也无法读取系统托管的私钥
- 本应用提供的是「台账登记」：把这次扫码的站点、账号与原始二维码内容存下来，便于日后查看与追溯

### 升级说明

- 使用与 v1.0.0 / v1.1.0 相同的签名密钥，可直接覆盖安装
- 首次启动顺序执行 v1→v2→v3→v4 迁移，迁移前自动快照至 filesDir/migration_backup
- 迁移失败回滚快照并提示，原有凭据不会被删除
- 实测：v2 库（含数据）升级到 v4，totp_items 与 passkey_items 数据完整保留

## v1.1.0（历史）

- versionCode：2
- 数据库 schema v2
- 应用锁、加密备份、TOTP 启停标签搜索、Passkey 元信息接入

## v1.0.0（历史）

- versionCode：1
- 数据库 schema v1
- 基础 TOTP：扫码、手动录入、列表、复制、删除