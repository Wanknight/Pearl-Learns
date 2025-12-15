# 应用图标资源说明

## 项目UI风格
- 主题：Material3
- 主色调：紫色 (#FF6200EE)
- 辅助色调：青色 (#FF03DAC5)
- 风格：简洁、现代

## 图标设计要求
1. **主图标 (ic_launcher)**：
   - 形状：自适应图标（Android 8.0+）
   - 背景色：紫色 (#FF6200EE)
   - 前景：白色圆形或简单几何图形
   - 尺寸要求：
     - mipmap-mdpi: 48x48px
     - mipmap-hdpi: 72x72px
     - mipmap-xhdpi: 96x96px
     - mipmap-xxhdpi: 144x144px
     - mipmap-xxxhdpi: 192x192px

2. **圆形图标 (ic_launcher_round)**：
   - 形状：圆形
   - 设计风格：与主图标保持一致
   - 尺寸要求：
     - mipmap-mdpi: 48x48px
     - mipmap-hdpi: 72x72px
     - mipmap-xhdpi: 96x96px
     - mipmap-xxhdpi: 144x144px
     - mipmap-xxxhdpi: 192x192px

## 已创建的资源
- `mipmap-anydpi-v26/ic_launcher.xml`：自适应图标定义
- `mipmap-anydpi-v26/ic_launcher_round.xml`：圆形自适应图标定义

## 后续步骤
请使用设计工具（如Figma、Adobe XD或Android Studio的Image Asset Studio）创建符合上述要求的PNG图标，并将它们放入对应的mipmap文件夹中。

### 使用Android Studio Image Asset Studio创建图标
1. 打开Android Studio
2. 右键点击app模块 > New > Image Asset
3. 选择Launcher Icons (Adaptive and Legacy)
4. 设置图标参数：
   - Foreground Layer: 选择简单的白色图形
   - Background Layer: 设置颜色为紫色 (#FF6200EE)
5. 点击Next > Finish
6. Android Studio会自动生成所有尺寸的图标

## 图标预览
- 背景：紫色 (#FF6200EE)
- 前景：白色圆形
- 整体效果：简洁、现代，符合Material3设计语言