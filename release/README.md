# ChronoKey 发布包

## v1.0.0

- 文件：ChronoKey-v1.0.0.apk
- 大小：35,991,992 bytes
- 包名：com.chronokey
- versionCode：1
- versionName：1.0.0
- minSdk：24（Android 7.0）
- targetSdk：36
- 签名：release 正式签名

### 校验

- APK SHA-256：9d877c526c82502f47b8b8bff018f6060f0ab50b0ddf798df486027d836b31bc
- 签名证书 SHA-256：11374dfb05a95d99001c0e527f1c1330f0bab1552dc0e24ab1bf290542faddf1

### 安装

```bat
adb install -r ChronoKey-v1.0.0.apk
```

或在手机上允许安装未知来源应用后直接打开 APK。

### 说明

- 本 APK 使用 release 签名，密钥库不随仓库分发
- 升级安装需使用同一签名密钥
- 卸载会清空本地加密数据库