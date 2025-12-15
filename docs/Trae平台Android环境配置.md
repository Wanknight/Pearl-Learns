# Trae平台Android开发环境配置

## 1. 在Trae平台中设置环境变量

### 步骤1：登录Trae平台
1. 打开Trae平台网页
2. 使用账号密码登录

### 步骤2：进入项目配置
1. 选择您的项目
2. 进入「项目设置」或「环境配置」页面

### 步骤3：添加环境变量
在环境变量配置页面，添加以下Android开发相关的环境变量：

| 变量名 | 变量值 | 说明 |
|--------|--------|------|
| JAVA_HOME | C:\Program Files\Eclipse Adoptium\jdk-11.0.29.7-hotspot | Java安装路径（根据实际情况调整） |
| ANDROID_HOME | C:\Users\用户名\Android\Sdk | Android SDK路径（根据实际情况调整） |
| PATH | %PATH%;%JAVA_HOME%\bin;%ANDROID_HOME%\platform-tools;%ANDROID_HOME%\tools;%ANDROID_HOME%\emulator | 扩展系统PATH变量 |
| GRADLE_USER_HOME | %USERPROFILE%\.gradle | Gradle用户目录 |

### 步骤4：保存配置
点击「保存」按钮，保存环境变量配置

## 2. 配置代码编译流程

### 步骤1：创建构建脚本
在项目根目录创建`build_android.bat`文件，内容如下：

```batch
@echo off
REM Android项目构建脚本

REM 检查Java环境
echo 检查Java环境...
java -version
if %errorlevel% neq 0 (
    echo 错误：Java环境配置失败
    exit /b 1
)

REM 检查Android SDK环境
echo 检查Android SDK环境...
adb version
if %errorlevel% neq 0 (
    echo 错误：Android SDK环境配置失败
    exit /b 1
)

REM 执行Gradle构建
echo 开始构建Android项目...
gradlew assembleDebug
if %errorlevel% neq 0 (
    echo 错误：项目构建失败
    exit /b 1
)

echo 构建成功！APK文件位置：app\build\outputs\apk\debug\app-debug.apk
```

### 步骤2：配置Trae平台编译流程
1. 进入Trae平台的「编译配置」页面
2. 点击「新建编译任务」
3. 配置编译参数：
   - 编译命令：`build_android.bat`
   - 工作目录：项目根目录
   - 触发方式：代码提交触发
4. 保存编译任务配置

## 3. 自动化流程配置

### 配置代码提交触发编译
1. 进入Trae平台的「Webhook配置」页面
2. 按照平台指引配置Git仓库的Webhook
3. 设置触发事件为「代码提交」或「Pull Request」
4. 关联到之前创建的编译任务

### 配置APK生成和管理
1. 在编译任务中添加「产物管理」配置
2. 设置产物路径：`app\build\outputs\apk\debug\*.apk`
3. 配置产物存储策略

### 配置错误处理和日志输出
1. 在编译任务中启用「日志保存」
2. 配置错误通知方式（邮件、短信等）
3. 设置构建失败时的处理策略

## 4. 测试与验证

### 步骤1：创建测试项目
1. 在Trae平台中创建一个简单的Android测试项目
2. 或使用本地已有的Android项目

### 步骤2：触发编译
1. 提交代码到Git仓库
2. 观察Trae平台是否自动触发编译任务
3. 查看编译日志和构建结果

### 步骤3：验证APK
1. 下载构建生成的APK文件
2. 安装到Android设备或模拟器
3. 运行应用，验证功能正常

## 5. 常见问题与解决方案

### 问题1：构建失败，提示"未找到gradle命令"
**解决方案**：确保项目根目录存在`gradlew`或`gradlew.bat`文件，或使用绝对路径指定gradle命令。

### 问题2：构建失败，提示"SDK版本不匹配"
**解决方案**：检查项目的`build.gradle`文件中的`compileSdkVersion`和`targetSdkVersion`，确保与已安装的SDK版本一致。

### 问题3：构建超时
**解决方案**：在Trae平台中调整编译任务的超时时间，或优化项目构建速度。

### 问题4：无法找到Android SDK
**解决方案**：确保ANDROID_HOME环境变量正确配置，且SDK路径存在。
