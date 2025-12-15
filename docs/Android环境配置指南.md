# Android开发环境配置指南

## 1. 确认JDK安装路径

### 查找JDK路径
1. 打开命令提示符（cmd）
2. 运行命令：`where java`
3. 输出类似：`C:\Program Files\Eclipse Adoptium\jdk-11.0.29.7-hotspot\bin\java.exe`
4. 去掉`\bin\java.exe`部分，得到JDK根路径

## 2. 确认Android SDK路径

### 从Android Studio查找SDK路径
1. 打开Android Studio
2. 点击菜单：`File` > `Settings`（Windows/Linux）或 `Android Studio` > `Preferences`（Mac）
3. 导航到：`Appearance & Behavior` > `System Settings` > `Android SDK`
4. 在窗口顶部可以看到SDK Location，复制该路径

## 3. 配置环境变量

### 手动配置方法

1. **打开环境变量设置**
   - 右键点击「此电脑」>「属性」>「高级系统设置」>「环境变量」

2. **配置JAVA_HOME**
   - 在「系统变量」中点击「新建」
   - 变量名：`JAVA_HOME`
   - 变量值：JDK安装根路径（如：`C:\Program Files\Eclipse Adoptium\jdk-11.0.29.7-hotspot`）

3. **配置ANDROID_HOME**
   - 在「系统变量」中点击「新建」
   - 变量名：`ANDROID_HOME`
   - 变量值：Android SDK安装路径（如：`C:\Users\用户名\Android\Sdk`）

4. **更新PATH变量**
   - 在「系统变量」中找到「Path」，点击「编辑」
   - 点击「新建」，添加以下路径：
     - `%JAVA_HOME%\bin`
     - `%ANDROID_HOME%\platform-tools`
     - `%ANDROID_HOME%\tools`
     - `%ANDROID_HOME%\emulator`

5. **点击「确定」保存所有设置**

### 使用脚本配置（推荐）

1. 以管理员身份打开PowerShell
2. 运行脚本：`.\android_env_config.ps1`
3. 重启终端或计算机以应用更改

## 4. 验证配置

打开新的命令提示符，运行以下命令验证配置：

```cmd
java -version
javac -version
adb version
```

如果所有命令都能正常输出版本信息，说明环境配置成功。

## 5. 安装Android SDK组件

1. 打开Android Studio
2. 进入SDK Manager（`File` > `Settings` > `Android SDK`）
3. 在「SDK Platforms」标签页，勾选需要的API版本（推荐API 28-34）
4. 在「SDK Tools」标签页，勾选：
   - Android SDK Build-Tools
   - Android SDK Command-line Tools
   - NDK (Side by Side)
   - CMake
5. 点击「Apply」安装所选组件

## 6. 验证Gradle

Android Studio会自动配置Gradle，无需额外安装。可以通过以下方式验证：

1. 打开Android Studio
2. 创建或打开一个Android项目
3. 等待Gradle同步完成
4. 运行项目，验证构建是否成功
