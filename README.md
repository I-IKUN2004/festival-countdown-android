# 节日倒计时（Festival Countdown）安卓 App

一个原生安卓 App：30 多个节日倒计时、每个节日自己的主题、自定义倒计时（生日 / 纪念日 / 旅行，支持农历）、提前 3 天和 1 天本地提醒、准备清单、置顶，以及**可配置的多实例桌面组件**。核心功能离线运行，并可选接入 Netlify + GitHub 加密云备份。

> **小组件为什么断网也能更新？**
>
> 这个 App 的小组件不像 Muse 的 Space 小组件那样显示服务器快照。
> 它是安卓原生的 `AppWidgetProvider`：
>
> 1. **倒计时在本机算**：每次更新时，App 用手机自己的时间
>    （`LocalDate.now()`，也就是手机系统时间）减去节日日期，
>    得到剩余天数。没有服务器、没有快照、没有 VPN，断网也一样算。
> 2. **更新由本机闹钟触发**：每天凌晨 0:05，`AlarmManager`
>    在手机上叫醒小组件，重新算一遍并刷新；开机、改时间、改时区、
>    在 App 里改了置顶或倒计时，也会立刻在本机刷新一次。
> 3. **核心功能不需要联网**：倒计时、小组件和提醒都在本机执行。
>    `INTERNET` 权限只供用户主动触发的云备份使用；不配置 Netlify
>    也不影响日常使用。提醒也是本地通知，到点由手机自己弹出。
>
> 所以：只要手机时间是对的，哪怕没有流量、没有 VPN、没有开 Muse，
> 桌面上的天数每天都会自己减。

## 功能

- **主界面**：30 多个节日按时间排序，显示剩余天数；下一个节日有
  实时倒计时（天 / 时 / 分 / 秒，每秒跳动）；支持搜索和分类筛选
  （法定假日 / 传统节日 / 公历节日 / 我的倒计时）。
- **节日日期**：农历节日（春节、元宵、清明、端午、七夕、中秋、
  重阳、冬至、腊八、除夕、龙抬头、中元节）用已核对的 2026–2030 年
  公历日期表；2030 年之后按农历月日换算。公历固定节日按月日每年
  滚动；母亲节（5 月第二个周日）、父亲节（6 月第三个周日）按
  第 n 个周日计算。
- **每个节日自己的主题**：选哪个节日，整屏就换成那个节日的样子。
  春节红金福字、灯笼、鞭炮、烟花；元宵花灯汤圆；清明青绿柳枝细雨
  （安静素雅）；端午粽子、龙舟、艾草、五彩绳；七夕粉紫星空鹊桥；
  中秋圆月、月饼、桂花、玉兔；国庆红旗中国红；圣诞绿树、礼物、
  雪花；冬至冰蓝雪花饺子；等等。列表里每行也有各自的图标和颜色。
- **自定义倒计时**：添加、编辑、删除生日、纪念日、旅行等；支持
  每年重复；支持农历日期（选农历月日，支持闰月），每年自动换算
  成当年的公历日期。
- **提前提醒**：只提前 **3 天和 1 天**两档（没有 7 天），提醒文案
  按节日不同（春节提醒买年货，端午提醒包粽子，中秋提醒买月饼…）。
  提醒是本地通知，用 `AlarmManager` 在本机定时，到点弹出；
  可在主界面分别开关 3 天档和 1 天档。
- **准备清单**：点进一个节日，下面有该节日的准备清单
  （春节：年货、春联、红包……；中秋：月饼、柚子……），可以勾选、
  自己加一项，勾选状态保存在手机上。
- **置顶**：每个节日 / 自定义倒计时都可以置顶，置顶的排在最上面，
  打开 App 默认先显示置顶的那个；大尺寸小组件下面也显示置顶的几个。
- **分享卡片**：点进节日详情，点“生成分享卡片”，生成一张
  1080×1920 带节日主题的图，保存到相册并可分享。
- **桌面组件中心**：支持主题大卡片、极简横卡、节日清单、指定倒计时 4 种样式；同一个 APP 可添加多个组件实例，每个实例独立设置样式和目标节日 / 纪念日。组件放在桌面后点击即可打开 APP。
- **Netlify + GitHub 云同步（可选）**：在手机上手动上传或恢复本地自定义倒计时、置顶、提醒开关和准备清单；数据先在手机端使用 AES-256-GCM 加密，再通过 Netlify Function 存入 GitHub。GitHub Token 只保存在 Netlify 环境变量中，不会写入 APK；公开仓库中也只保存加密密文。

## 技术

- 语言：Kotlin，界面：Jetpack Compose（Material 3）
- 最低安卓版本：Android 8.0（API 26），目标版本：Android 14（API 34）
- 本地存储：SharedPreferences + JSON（默认只存在手机；用户主动同步时上传加密备份）
- 提醒：`AlarmManager` + `BroadcastReceiver`（本地通知）
- 小组件：`AppWidgetProvider` + 每天凌晨的 `AlarmManager` 闹钟
- 农历换算：1900–2099 年标准农历数据表（`data/LunarCalendar.kt`），
  用于 2030 年之后的农历节日和农历生日换算
- **离线优先**：节日日期、倒计时、提醒、桌面组件都在本机运行；只有用户主动使用云同步时才联网

## 在 Android Studio 里打开

1. 安装 [Android Studio](https://developer.android.com/studio)
   （建议最新稳定版）和 JDK 17（Android Studio 自带）。
2. 把本文件夹整个拷到电脑上，用 Android Studio 打开
   `festival-countdown-android` 文件夹（Open an Existing Project，
   选这个文件夹）。
3. 第一次打开时，Android Studio 会自动下载 Gradle 和 Android SDK
   （需要联网一次，之后本机编译和 App 运行都不再需要联网）。
4. 等右下角同步完成，就可以点运行（▶）装到连接的手机上，
   或者按下面方法打包 APK。

## 打包 APK（命令行）

```bash
cd festival-countdown-android
./gradlew assembleDebug
```

打包完成后，APK 在：

```
app/build/outputs/apk/debug/app-debug.apk
```

第一次打包需要联网下载 Gradle、Android SDK 和依赖库；
打包成功后，APK 本身运行不需要联网。

> 如果本机没有 `gradlew` 可执行权限，先执行：
> `chmod +x gradlew`

## 构建验证说明

这个源码包**没有附带 APK**。本次修改环境无法访问 Gradle 分发服务器，
`./gradlew assembleDebug` 在下载 Gradle 8.7 时因网络 DNS 不可用而中断；
容器也没有可用的 Android SDK。因此目前已完成源码与配置静态检查，
但不能把它说成“已经完整编译通过”。

仓库新增了 GitHub Actions 工作流 `.github/workflows/build.yml`：
连接仓库并推送代码后，会在 GitHub Runner 上安装 JDK 17 和 Android SDK，
自动构建 Debug APK，并将 APK 保存为 Actions Artifact。打上 `v*`
版本标签时，还会生成附带 APK 的 GitHub Release。

## 在手机上安装 APK

1. 把 `app-debug.apk` 传到手机上（微信 / QQ / 数据线 / U 盘都可以）。
2. 在手机上点开 APK 文件安装。
3. 手机会提示“未知来源应用”：按提示去设置里允许这一次安装
   （设置 → 应用 → 特殊权限 → 安装未知应用 → 允许你用的那个
   文件管理器 / 微信 / 浏览器）。
4. 装好后桌面出现“节日倒计时”图标，点开就能用。
5. 提醒功能需要允许通知权限：打开 App 时按提示允许；
   如果没弹出来，去设置 → 应用 → 节日倒计时 → 通知，打开允许。

## 添加桌面小组件

1. 在 App 主界面点顶部「组件」，也可以回到手机桌面长按空白处，
   打开「小组件 / Widgets」列表。
2. 找到「节日倒计时」，将组件拖到桌面；支持的桌面启动器也可以
   在 App 的组件中心点「添加到桌面」快速发起添加请求。
3. 添加时会进入配置页，可以选择四种样式：主题大卡片、极简横卡、
   节日清单、指定倒计时。指定倒计时可以选择内置节日或自己的生日、
   纪念日等自定义事件。
4. 可以重复添加多个组件。每个桌面实例分别保存样式和指定目标，
   互不影响；添加后仍可按桌面启动器的方式调整组件大小。
5. 点击组件即可打开 App。置顶事件会优先出现在主题卡片或清单中。

## 小组件离线更新说明

- 小组件每天凌晨 0:05 由手机自己的闹钟触发刷新，不用联网、
  不用挂 VPN、不用开 Muse，飞行模式下到了第二天也会变。
- 如果某天早上发现天数没变，先看手机时间对不对（设置 → 日期
  和时间 → 自动确定时间），再点一下小组件打开 App，
  打开 App 时会立刻刷新一次小组件。
- 部分手机（省电策略比较严的机型）可能会延迟闹钟：如果经常
  延迟，去设置 → 电池 → 节日倒计时 → 允许后台活动，
  并把 App 加入电池优化白名单。

## 项目结构

```
festival-countdown-android/
├── README.md                          本说明
├── settings.gradle.kts                Gradle 工程配置
├── build.gradle.kts                   顶层构建配置
├── gradle.properties
├── gradlew / gradlew.bat              Gradle 包装器
├── gradle/wrapper/                    Gradle 包装器配置
└── app/
    ├── build.gradle.kts               App 构建配置（SDK 版本、依赖）
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml        权限与组件声明（云同步按需联网）
        ├── res/
        │   ├── layout/widget_countdown.xml   小组件布局
        │   ├── xml/countdown_widget_info.xml 小组件尺寸/配置
        │   └── values/                应用名、主题
        └── java/com/ikun/festivalcountdown/
            ├── MainActivity.kt        主界面：列表、详情、添加/编辑、分享卡片
            ├── ReminderReceiver.kt    提前 3 天 / 1 天本地提醒
            ├── BootReceiver.kt        开机后重新安排刷新和提醒
            ├── data/
            │   ├── Festivals.kt       30+ 节日、日期表、主题、提醒文案、清单
            │   ├── LunarCalendar.kt   农历换算（1900–2099 年表）
            │   └── Store.kt           本地存储（自定义倒计时、置顶、清单、提醒开关）
            ├── widget/
            │   ├── CountdownWidgetProvider.kt   多实例桌面组件（本地算天数）
            │   ├── WidgetConfigStore.kt         每个组件独立配置
            │   ├── WidgetConfigureActivity.kt   添加组件时的配置页
            │   ├── WidgetScreens.kt             组件中心与样式选择
            │   └── WidgetRefreshScheduler.kt    每天凌晨 0:05 的本机闹钟
            └── sync/
                ├── CloudSyncScreen.kt           Netlify / GitHub 同步页面
                ├── CloudSyncSettingsStore.kt    Android Keystore 加密保存连接密钥
                └── NetlifySyncClient.kt         AES-256-GCM 加密与 HTTPS 通信

netlify/
└── functions/countdown-sync.mjs                GitHub 加密备份读写接口
netlify.toml                                    Netlify 部署配置
netlify-site/index.html                         Netlify 服务说明页
```

## Netlify + GitHub 云同步配置

云同步是可选功能。未配置 Netlify 时，APP 仍按原方式离线工作。

### 1. 将仓库部署到 Netlify

仓库：<https://github.com/I-IKUN2004/festival-countdown-android>

在 Netlify 中选择 **Add new project → Import an existing project**，连接该 GitHub 仓库并部署。项目根目录使用仓库根目录；`netlify.toml` 已配置静态发布目录 `netlify-site` 和函数目录 `netlify/functions`，不需要额外构建命令。

### 2. 配置 Netlify 环境变量

在站点的 Environment variables 中添加以下变量，作用范围至少包含 **Functions**：

| 变量 | 值 |
|---|---|
| `GITHUB_TOKEN` | GitHub Fine-grained PAT，仅授权本仓库的 **Contents: Read and write** |
| `GITHUB_OWNER` | `I-IKUN2004` |
| `GITHUB_REPO` | `festival-countdown-android` |
| `GITHUB_BRANCH` | `countdown-backups`（首次上传时自动创建） |
| `SYNC_SECRET` | 自己生成的随机长密钥，至少 16 个字符 |

保存后重新部署 Netlify 站点。不要把 `GITHUB_TOKEN` 写入 Android 源码、APP 设置或 GitHub Actions 文件。

### 3. 在 APP 中连接

打开 APP 顶部的「云同步」，填写：

- Netlify Function 地址：`https://你的站点.netlify.app/.netlify/functions/countdown-sync`
- 同步密钥：与 Netlify 的 `SYNC_SECRET` 完全一致

点击「保存连接」后即可手动「上传备份」或「恢复备份」。密钥保存在 Android Keystore 加密保护的本机设置中。上传前，APP 使用 PBKDF2 派生密钥并通过 AES-256-GCM 加密备份；GitHub 文件 `data/countdown-backup.enc.json` 只包含密文。忘记同步密钥将无法解密历史备份。

**注意：**首次使用前先在 APP 中上传一次，Netlify Function 会自动创建独立的 `countdown-backups` 分支并写入加密备份，避免每次同步都触发主分支构建或 Netlify 重新部署。恢复会覆盖本机的自定义倒计时、置顶、提醒设置和准备清单，APP 会先弹出确认提示。

## GitHub Actions 自动打包

向 `main` 推送代码或手动运行 Actions 的 **Build Android APK** 工作流，都会生成一个 APK Artifact。推送形如 `v1.1.0` 的版本标签时，还会自动创建 GitHub Release 并附上 APK。

## 已知限制

- 农历节日日期表已核对到 2030 年；2030 年之后农历节日用农历表
  换算，清明 / 冬至用节气日期滚动（4 月 5 日 / 12 月 22 日附近，
  个别年份可能差一天）。
- 提醒是本地通知：需要允许通知权限；手机重启后 App 会自动
  重新安排提醒，不用手动打开。
- 分享卡片保存到相册需要存储权限（Android 10 及以上由系统
  相册接口处理，一般不需要额外授权）。
