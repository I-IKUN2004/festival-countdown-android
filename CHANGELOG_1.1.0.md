# 1.1.0

## 新增
- 增加桌面组件中心，可从 APP 发起添加桌面组件。
- 支持主题大卡片、极简横卡、节日清单、指定倒计时四种组件样式。
- 每个桌面组件实例分别保存样式和目标事件，可重复添加多个组件。
- 增加可选 Netlify + GitHub 云备份：手机端 AES-256-GCM 加密，Netlify Function 负责认证和 GitHub 文件读写。
- 同步密钥通过 Android Keystore 加密保存在本机；GitHub Token 只保存在 Netlify 环境变量。
- 增加 GitHub Actions Debug APK 自动构建工作流。

## 调整
- Gradle Wrapper 更新到 8.7，以匹配项目 Android Gradle Plugin 8.5.2 的最低版本要求。
- 版本号更新为 1.1.0（versionCode 2）。
- 原有倒计时、提醒和桌面组件继续在本机运行；只有用户主动同步时才联网。

## 验证情况
- Android XML、Manifest、GitHub Actions YAML 静态解析通过。
- Netlify Function 的鉴权、备份分支初始化、加密数据上传和下载模拟测试通过。
- 本次执行环境无法解析 `services.gradle.org`，且没有可用 Android SDK，因此没有声称 Android APK 已完整构建通过。
