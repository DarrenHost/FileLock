# FileLock APK 构建指南

## 构建状态
✅ **最新构建成功**: 2026-06-20 06:00
- **APK 文件**: `/home/kevin/FileLock/FileLock-debug.apk` (5.2MB)
- **版本**: Debug v1.0

## 项目信息
- **包名**: com.github.darrenhost.filelock
- **项目位置**: /home/kevin/FileLock/

## 构建方式

### 方式一：Android Studio（推荐）
1. 打开 Android Studio
2. 选择 `File` → `Open` → 选择 `/home/kevin/FileLock/` 目录
3. 等待 Gradle 同步完成
4. 点击 `Build` → `Build Bundle(s) / APK(s)` → `Build APK(s)`
5. APK 生成位置：`app/build/outputs/apk/debug/app-debug.apk`

### 方式二：命令行构建（需要配置环境）

```bash
# 设置环境变量
export ANDROID_HOME=$HOME/Android/Sdk
export ANDROID_SDK_ROOT=$HOME/Android/Sdk
export PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/build-tools/34.0.0

# 进入项目目录
cd ~/FileLock

# 使用 Gradle Wrapper 构建（首次运行会自动下载 Gradle）
./gradlew assembleDebug

# 或使用系统 Gradle（如果已安装）
gradle assembleDebug
```

APK 输出位置：`app/build/outputs/apk/debug/app-debug.apk`

## 发布版本（Release APK）

```bash
./gradlew assembleRelease
```

APK 输出位置：`app/build/outputs/apk/release/app-release-unsigned.apk`

## 依赖要求
- JDK 17+
- Android SDK 34
- Android Build Tools 34.0.0+
- Gradle 8.0+

## 项目结构
```
FileLock/
├── app/
│   ├── src/main/
│   │   ├── java/com/github/darrenhost/filelock/
│   │   │   └── MainActivity.java      # 主 Activity（显示时间）
│   │   ├── res/
│   │   │   ├── layout/
│   │   │   │   └── activity_main.xml  # 布局文件（黑金主题）
│   │   │   └── values/
│   │   │       ├── colors.xml         # 颜色定义
│   │   │       ├── strings.xml        # 字符串资源
│   │   │       └── themes.xml         # 主题样式
│   │   └── AndroidManifest.xml        # 应用清单
│   ├── build.gradle                   # 应用级构建配置
│   └── proguard-rules.pro             # 代码混淆规则
├── gradle/wrapper/
│   └── gradle-wrapper.properties      # Gradle Wrapper 配置
├── build.gradle                       # 项目级构建配置
├── settings.gradle                    # 项目设置
└── gradle.properties                  # Gradle 属性
```

## 功能说明
- 实时显示当前日期和时间（格式：yyyy-MM-dd HH:mm:ss）
- 每秒自动更新时间
- 黑金配色主题（背景 #1a1a1a，文字 #d4af37）
- 最小支持 Android 7.0 (API 24)
