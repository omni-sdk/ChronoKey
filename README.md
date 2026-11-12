# ChronoKey

离线优先的 Android TOTP 验证器，支持摄像头扫描 `otpauth://totp` 二维码与手动录入，兼容 GitHub 等标准 TOTP 服务。生成验证码完全离线，联网仅作为后续可选扩展。

## 功能特性

- 摄像头扫码添加：CameraX 预览 + ML Kit Barcode，仅识别 `otpauth://totp`，识别成功后立即停止分析，避免重复解析
- 手动录入：发行方、账号、Base32 密钥，支持周期、位数、算法选择，入库前校验 Base32 合法性
- 令牌列表：发行方 + 账号 + 6 位动态验证码，30 秒倒计时进度条，归零自动刷新
- 一键复制：点击卡片复制当前验证码到剪贴板
- 长按删除：长按卡片弹出确认对话框
- 全局单计时器：一个 1 秒 StateFlow 驱动全部令牌刷新，避免每卡片独立定时器造成抖动与泄漏
- 本地加密存储：Room 持久化，secret 字段使用 Android Keystore 中的 AES-GCM 密钥加密，禁止明文入库
- 离线可用：无网络时扫码、生成验证码全部可用
- 深色/浅色主题：跟随系统

## 技术栈

| 模块 | 组件 |
| ---- | ---- |
| 语言 | Kotlin 2.0.21 |
| UI | Jetpack Compose + Material3 |
| 路由 | Navigation Compose |
| 权限 | Accompanist Permissions |
| 相机 | CameraX 1.3.4 |
| 二维码识别 | ML Kit Barcode Scanning 17.3.0 |
| 数据库 | Room 2.6.1（KSP） |
| 加密 | Android Keystore + AES/GCM/NoPadding |
| 异步 | Kotlin Coroutine + StateFlow |
| 构建 | AGP 8.7.2 + Gradle 8.10.2 + JDK 17 目标 |

## 目录结构

```
ChronoKey/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/chronokey/
│       │   │   ├── ChronoKeyApp.kt
│       │   │   ├── MainActivity.kt
│       │   │   ├── data/
│       │   │   │   ├── TotpRepository.kt
│       │   │   │   └── local/
│       │   │   │       ├── AppDatabase.kt
│       │   │   │       ├── SecureStorage.kt
│       │   │   │       ├── TotpDao.kt
│       │   │   │       └── TotpItem.kt
│       │   │   ├── domain/
│       │   │   │   ├── OtpUriParser.kt
│       │   │   │   └── TotpEngine.kt
│       │   │   └── ui/
│       │   │       ├── ViewModel.kt
│       │   │       ├── components/OtpCard.kt
│       │   │       ├── navigation/AppNavHost.kt
│       │   │       ├── screens/HomeScreen.kt
│       │   │       ├── screens/ManualEntryScreen.kt
│       │   │       ├── screens/ScanScreen.kt
│       │   │       └── theme/Theme.kt
│       │   └── res/
│       │       ├── drawable/ic_launcher.xml
│       │       ├── values/strings.xml
│       │       ├── values/themes.xml
│       │       └── xml/backup_rules.xml
│       │       └── xml/data_extraction_rules.xml
│       └── test/java/com/chronokey/TotpEngineTest.kt
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradle/wrapper/gradle-wrapper.properties
└── docs/
```

## 环境要求

- JDK 17 或 21（Gradle 运行环境建议 17/21，避免使用过新 JDK 导致插件不兼容）
- Android SDK：platforms;android-36、build-tools;34.0.0 或 36.0.0、platform-tools
- Gradle 8.10.2（或使用项目 wrapper）
- 设备/模拟器：Android 7.0（API 24）及以上

## 构建

1. 配置 SDK 路径（项目根目录 `local.properties`）：

```
sdk.dir=D\:\\env\\android-sdk
```

2. 设置 JAVA_HOME 指向 JDK 17/21，执行：

```bat
gradle :app:assembleDebug --no-daemon
```

3. 产物：

```
app/build/outputs/apk/debug/app-debug.apk
```

## 安装与运行

```bat
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.chronokey/.MainActivity
```

## 使用说明

1. 首页点击右下角 `+`，选择「扫码添加」或「手动输入」
2. 扫码：授权相机权限后对准 `otpauth://totp` 二维码，识别成功弹出确认框，保存后返回首页
3. 手动：填写发行方、账号、Base32 密钥，可选周期/位数/算法，保存
4. 首页点击卡片复制验证码；长按卡片删除
5. 倒计时条归零时验证码自动刷新

支持的 otpauth 参数：

```
otpauth://totp/Issuer:account?secret=BASE32&period=30&digits=6&algorithm=SHA1
```

仅支持 `totp`，不支持 `hotp`。算法支持 SHA1 / SHA256 / SHA512。

## 安全设计

- 密钥加密：`SecureStorage` 使用 Android Keystore 生成 AES-256-GCM 密钥，密文格式 `base64(iv):base64(cipherText)`
- 数据库：Room 单表 `totp_items`，secret 字段始终存密文
- 备份排除：`backup_rules.xml` 与 `data_extraction_rules.xml` 排除 database 域，避免云备份与设备迁移带走密文数据库
- 日志：代码不打印 secret 与验证码
- 令牌与凭据：仓库不包含任何访问令牌
- 卸载清空：数据库随应用卸载删除

注意：Keystore 密钥与设备绑定，卸载重装后旧密文无法解密，属预期行为。

## 测试

```bat
gradle :app:testDebugUnitTest --no-daemon
```

`TotpEngineTest` 覆盖 RFC 6238 SHA1 测试向量、Base32 合法性、剩余秒数计算。

## 已知限制与后续计划

- 当前仅调试签名，发布需配置正式签名
- 可选扩展：NTP 校时、加密备份导入导出、搜索、排序置顶、生物识别、批量操作、HOTP
- compileSdk 36 下 AGP 8.7.2 会给出兼容性警告，可升级 AGP 或抑制警告
- 部分 Compose API 已弃用（ArrowBack、menuAnchor、LocalLifecycleOwner），后续统一替换

## 版本

- v1.0.0 初始版本：扫码、手动录入、列表、复制、删除、TOTP 引擎、加密存储