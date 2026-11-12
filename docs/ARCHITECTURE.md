# ChronoKey 架构说明

## 分层

```
UI（Compose）
  HomeScreen / ScanScreen / ManualEntryScreen / OtpCard
        ↓ StateFlow
ViewModel（HomeViewModel）
  令牌列表、全局计时器、增删、明文缓存
        ↓
业务核心
  OtpUriParser（otpauth 解析）
  TotpEngine（RFC 6238）
        ↓
数据层
  TotpRepository（明文/密文转换）
  TotpDao / AppDatabase（Room）
  SecureStorage（Android Keystore AES-GCM）
        ↓
系统能力
  CameraX、ML Kit、剪贴板、权限
```

## 关键设计

### 1. 全局单计时器

`HomeViewModel.startTicker()` 每 1 秒更新一次 StateFlow，遍历当前令牌列表统一重算验证码、剩余秒数、进度。避免每个卡片各自 `LaunchedEffect` 定时器带来的抖动、内存泄漏与不同步。

### 2. 明文 secret 生命周期

secret 入库前由 `SecureStorage.encrypt` 加密；读取时 `TotpRepository.getPlainSecret` 解密，仅保存在 ViewModel 内存缓存 `plainSecretCache` 中，不落盘、不写日志。UI 层 `TokenUi.plainSecret` 仅用于生成验证码。

### 3. 扫码去重

`CameraPreview` 中 `hasResult` 标志保证一次扫码只回调一次；识别成功后不再处理后续帧。ML Kit 扫描器在 `DisposableEffect` 中关闭，执行器关闭，相机绑定页面 LifecycleOwner，页面退出自动释放。

### 4. TOTP 引擎

`TotpEngine.generate` 实现 RFC 6238：Base32 解码 → HMAC（SHA1/256/512）→ 动态截断 → 取模位数。`remainingSeconds` 与 `progress` 供倒计时条使用。Base32 解码自行实现，自动清理非法字符并兼容大小写。

### 5. otpauth 解析

`OtpUriParser.parse` 校验 scheme=`otpauth`、host=`totp`，解析 path 中 `issuer:account`，缺 issuer 时回退查询参数 `issuer`。secret 必须通过 Base32 校验，否则返回 null，由 UI 提示“不是有效的 TOTP 二维码”。

### 6. 加密存储

`SecureStorage` 首次使用时在 Android Keystore 创建别名 `chronokey_secret_key` 的 AES-256-GCM 密钥，加密随机 IV，存储格式 `base64(iv):base64(cipherText)`。密钥不可导出，与设备绑定。

### 7. 备份策略

`allowBackup=false`，并在 `backup_rules.xml`、`data_extraction_rules.xml` 中排除 database 域，防止密文数据库被云备份或设备迁移带出。

## 数据模型

`TotpItem`（Room 表 `totp_items`）：

| 字段 | 类型 | 说明 |
| ---- | ---- | ---- |
| id | Long | 主键自增 |
| issuer | String | 发行方 |
| account | String | 账号 |
| secret | String | 密文 |
| period | Int | 周期，默认 30 |
| digits | Int | 位数，默认 6 |
| algorithm | String | SHA1/SHA256/SHA512 |
| createdAt | Long | 创建时间 |
| sortOrder | Int | 排序预留 |

## 页面路由

`AppNavHost` 定义 `home`、`scan`、`manual` 三个路由，共享同一个 `HomeViewModel` 实例，新增令牌后首页自动通过 Flow 刷新。

## 错误与边界

- 相机初始化异常：捕获并记录日志，不崩溃
- 权限拒绝：扫码页展示引导文案与重新申请按钮
- 非 otpauth 二维码：弹窗提示
- Base32 非法：手动录入表单就地报错
- 相机页面销毁：解绑相机、关闭扫描器与执行器