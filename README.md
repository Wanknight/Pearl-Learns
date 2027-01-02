# Android项目开发与编译指南

## 1. 项目简介

制作或更新小珍珠的伙伴、装扮和场景时，请查看[珍珠岛伙伴设计与交付标准](design/pearl/README.md)，其中包含定稿、表情表、衣橱实测图、生成提示词和 Android 资源重建步骤。

本项目是一个基于Kotlin的Android应用示例，使用Gradle构建系统，可以在Windows环境下通过Trae CN平台进行开发和编译。

## 2. 环境配置要求

### 2.1 必须安装的软件

1. **Java Development Kit (JDK)**
   - 版本：JDK 11或以上
   - 下载地址：https://adoptium.net/

2. **Android Studio**
   - 包含Android SDK和Android Build Tools
   - 下载地址：https://developer.android.com/studio

3. **Git**
   - 版本控制系统，用于代码管理
   - 下载地址：https://git-scm.com/

### 2.2 环境变量配置

需要配置以下环境变量：

| 变量名 | 变量值 | 说明 |
|--------|--------|------|
| JAVA_HOME | C:\Program Files\Eclipse Adoptium\jdk-11.0.29.7-hotspot | Java安装路径（根据实际情况调整） |
| ANDROID_HOME | C:\Users\用户名\Android\Sdk | Android SDK路径（根据实际情况调整） |
| PATH | %PATH%;%JAVA_HOME%\bin;%ANDROID_HOME%\platform-tools;%ANDROID_HOME%\tools;%ANDROID_HOME%\emulator | 扩展系统PATH变量 |
| GRADLE_USER_HOME | %USERPROFILE%\.gradle | Gradle用户目录 |

## 3. 项目结构

```
├── app/                                # 应用模块
│   ├── src/                            # 源代码目录
│   │   ├── main/                       # 主代码目录
│   │   │   ├── java/                   # Java/Kotlin源代码
│   │   │   │   └── com/example/myapp/  # 包名目录
│   │   │   │       └── MainActivity.kt # 主活动
│   │   │   ├── res/                    # 资源目录
│   │   │   │   ├── layout/             # 布局文件
│   │   │   │   ├── values/             # 字符串、颜色等资源
│   │   │   │   └── mipmap-*/           # 不同密度的图标
│   │   │   └── AndroidManifest.xml     # 应用清单
│   │   └── test/                       # 测试代码目录
│   └── build.gradle                    # 模块构建配置
├── gradle/                             # Gradle包装器目录
│   └── wrapper/                        # Gradle包装器文件
├── build.gradle                        # 项目构建配置
├── settings.gradle.kts                 # 项目设置
├── gradle.properties                   # Gradle属性配置
├── gradlew                             # Linux/Mac Gradle包装器脚本
├── gradlew.bat                         # Windows Gradle包装器脚本
├── build_android.bat                   # 自定义Android构建脚本
├── run_android.bat                     # 自定义Android运行脚本
└── clean_android.bat                   # 自定义Android清理脚本
```

## 4. 构建与运行脚本

### 4.1 构建脚本 (build_android.bat)

用于编译Android项目，生成APK文件。

**使用方法：**
```cmd
.uild_android.bat
```

**功能：**
- 检查Java环境
- 检查Android SDK环境
- 执行Gradle构建
- 生成APK文件（位于：app\build\outputs\apk\debug\app-debug.apk）

### 4.2 运行脚本 (run_android.bat)

用于将APK安装到Android设备或模拟器并运行。

**使用方法：**
```cmd
.
un_android.bat
```

**功能：**
- 检查Java环境
- 检查Android SDK环境
- 检查设备连接
- 安装APK到设备
- 启动应用

### 4.3 清理脚本 (clean_android.bat)

用于清理构建产物。

**使用方法：**
```cmd
.\clean_android.bat
```

**功能：**
- 清理构建产物
- 删除临时文件

## 5. Trae CN平台配置

### 5.1 环境变量配置

1. 登录Trae CN平台
2. 进入项目的「环境配置」页面
3. 添加以下环境变量：
   - JAVA_HOME
   - ANDROID_HOME
   - PATH
   - GRADLE_USER_HOME

### 5.2 编译任务配置

1. 进入项目的「编译配置」页面
2. 点击「新建编译任务」
3. 配置编译参数：
   - 编译命令：`build_android.bat`
   - 工作目录：项目根目录
   - 触发方式：代码提交触发
4. 保存编译任务配置

### 5.3 产物管理

1. 在编译任务中添加「产物管理」配置
2. 设置产物路径：`app\build\outputs\apk\debug\*.apk`
3. 配置产物存储策略

## 6. Android Studio集成

### 6.1 导入项目

1. 打开Android Studio
2. 选择「Open an existing project」
3. 选择项目根目录
4. 等待Gradle同步完成

### 6.2 运行应用

1. 连接Android设备或启动Android模拟器
2. 点击「Run」按钮或使用快捷键Shift+F10
3. 选择目标设备
4. 等待应用安装并运行

## 7. 常见问题及解决方案

### 7.1 问题：构建失败，提示"未找到java命令"

**解决方案：**
- 检查JAVA_HOME环境变量是否正确配置
- 检查PATH环境变量是否包含%JAVA_HOME%\bin
- 确认JDK已正确安装

### 7.2 问题：构建失败，提示"未找到adb命令"

**解决方案：**
- 检查ANDROID_HOME环境变量是否正确配置
- 检查PATH环境变量是否包含%ANDROID_HOME%\platform-tools
- 确认Android SDK已正确安装

### 7.3 问题：构建失败，提示"SDK版本不匹配"

**解决方案：**
- 打开Android Studio，更新Android SDK到最新版本
- 检查app/build.gradle文件中的compileSdk和targetSdk版本是否与已安装的SDK版本一致

### 7.4 问题：运行脚本提示"未检测到连接的设备"

**解决方案：**
- 确认Android设备已通过USB连接并启用了开发者选项
- 确认Android模拟器已启动
- 运行`adb devices`命令检查设备连接状态

## 8. 开发建议

1. **使用Android Studio进行开发**：Android Studio提供了丰富的开发工具和模拟器，方便进行应用开发和调试。

2. **定期更新依赖**：定期更新项目依赖，确保使用最新的Android支持库和第三方库。

3. **编写单元测试**：为关键功能编写单元测试，确保代码质量和稳定性。

4. **使用版本控制**：使用Git进行版本控制，定期提交代码，避免代码丢失。

5. **遵循Android开发最佳实践**：遵循Android开发最佳实践，编写高质量、高性能的应用。

## 9. 联系方式

如有任何问题，请联系项目维护人员。
