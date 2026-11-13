# ChronoKey 发布包

## v1.1.0（当前）

- 文件：ChronoKey-v1.1.0.apk
- 包名：com.chronokey
- versionCode：2
- versionName：1.1.0
- minSdk：24（Android 7.0）
- targetSdk：36
- 签名：release 正式签名（与 v1.0.0 同一密钥库）
- APK SHA-256：94b79d7a77b7a26ef2010c2d3dcaef9b61243684305ccde3142b77562e4dae5d
- 签名证书 SHA-256：11374dfb05a95d99001c0e527f1c1330f0bab1552dc0e24ab1bf290542faddf1

### v1.1.0 变更

- 数据库 schema v1 → v2，显式迁移，移除 destructive fallback
- 迁移前自动快照，失败回滚并提示，不删库
- TOTP 条目支持启用/禁用、标签、编辑、最后使用时间
- 全局搜索（发行方 / 账号 / 标签）
- 长按菜单：复制、编辑、启停、删除
- 剪贴板定时自动清理（默认 30 秒，可开关）
- 应用锁：指纹 / 人脸 / 设备凭据，切后台 30 秒自动锁定
- 本地日志面板，只记录操作事件，不含密钥
- 加密备份导出 / 导入（PBKDF2 + AES-256-GCM），冲突逐项选择
- Passkey 模块：CredentialManager 接入、元信息入库、与 TOTP 同列表展示
- 扫码分流：otpauth → TOTP，webauthn/fido → 通行密钥提示，其他 → 文本预览

### 升级说明

- 使用与 v1.0.0 相同的签名密钥，可直接覆盖安装
- 首次启动执行 v1→v2 迁移，迁移前自动快照至 filesDir/migration_backup
- 迁移失败会回滚快照并提示，原有凭据不会被删除
- 卸载会清空本地加密数据库，建议先导出备份

### Passkey 能力边界

- 最低要求 Android 14（API 34），低版本自动隐藏入口
- 私钥由系统 CredentialManager / Keystore 托管，本应用不接触、不导出
- 跨设备 caBLE 扫码注册由系统凭据服务接管，本版本未自研 CTAP2/caBLE 传输层

## v1.0.0（历史）

- 文件：ChronoKey-v1.0.0.apk
- versionCode：1
- versionName：1.0.0
- APK SHA-256：9d877c526c82502f47b8b8bff018f6060f0ab50b0ddf798df486027d836b31bc