# 构建与运行

## 前置

- JDK 17 或 21
- Android SDK：platforms;android-36、build-tools、platform-tools
- Gradle 8.10.2

## local.properties

项目根目录创建 `local.properties`：

```
sdk.dir=D\:\\env\\android-sdk
```

该文件已被 `.gitignore` 忽略，不提交。

## 构建

```bat
set "JAVA_HOME=D:\env\jdk-21.0.5+11"
set "PATH=%JAVA_HOME%\bin;%PATH%"
gradle :app:assembleDebug --no-daemon
```

产物：`app/build/outputs/apk/debug/app-debug.apk`

## 安装

```bat
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## 启动

```bat
adb shell am start -n com.chronokey/.MainActivity
```

## 单元测试

```bat
gradle :app:testDebugUnitTest --no-daemon
```

## 常见问题

1. 依赖下载超时
   在 `settings.gradle.kts` 中使用阿里云镜像或检查网络代理。

2. SDK Platform 缺失或压缩包损坏
   用 sdkmanager 安装 `platforms;android-36`，或删除 `.temp` 后重试。

3. JDK 版本过高导致 Gradle 插件不兼容
   将 `JAVA_HOME` 指向 JDK 17/21，不要使用过新的 JDK 运行 Gradle。

4. 相机无法打开
   检查设备是否授予相机权限；部分设备需在系统设置中允许应用使用相机。

5. 验证码始终错误
   检查系统时间是否准确；TOTP 对时间偏差敏感，超过 ±30 秒会失效。