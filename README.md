# 快乐日记 · Happy Diary

[English](README.en.md)

一款**本地优先、无广告、无账号**的安卓习惯记录与倒班日历应用。用 Kotlin + Jetpack Compose + Material 3 编写，界面为清新的薄荷绿风格，支持深色模式与 Material You 动态取色。

它最初是作者的个人自用工具：每天记录习惯打卡，同时按「四周白班 / 四周晚班」的节奏自动推算倒班班次。当前版本 **v4.1**。v4.0 参考了 Loop Habit Tracker、Habo、Grit 等开源习惯应用的设计思路（仅借鉴思路，未复制代码）全面重写。

## 功能

| 页面 | 内容 |
| --- | --- |
| **今天** | 本周日期条切换补记、今日进度环、连续签到、班次与下次换班日期；计数 / 开关 / 备注三类习惯卡片，点完即时保存 |
| **日历** | 滑动翻月、班次底色、签到与记录标记、本月汇总、全年 12 个月倒班总览、选中日期补记 |
| **统计** | 连续签到与最长连续、最近 12 周热力图、周 / 月 / 年趋势、24 小时活跃分布、各项目完成率与 streak |
| **设置** | 主题（跟随系统 / 浅色 / 深色）、动态取色、倒班起止日期选择、本地备份恢复、JSON / CSV 导入导出、WebDAV 备份 |

## 特点

- **本地优先**：数据只存在手机本地 JSON 文件中，无账号、无广告、无统计 SDK；唯一权限是 `INTERNET`，仅用于你自己配置的 WebDAV 备份
- **倒班推算**：以开始日期为锚点，四周白班、四周晚班无限轮换，前后任意日期都能算
- **数据可靠**：原子写入 + 备份副本，文件损坏不会静默清空；恢复备份前先校验、确认并留快照
- **WebDAV 备份**：支持坚果云等标准 WebDAV 服务，密码用 Android KeyStore AES-GCM 加密存储
- **现代 UI**：Material 3、自适应导航（手机底部栏 / 大屏侧边栏）、大触控目标、无障碍语义

## 技术栈

- Kotlin、Jetpack Compose、Material 3
- 单 Activity + 单 ViewModel + StateFlow
- 本地 JSON 存储（Gson），无数据库
- minSdk 26 / targetSdk 36 / compileSdk 36
- 核心逻辑（倒班、统计、备份编解码）有单元测试覆盖

## 构建

需要 JDK 17 与 Android SDK（platform 36、build-tools 36）。

```bash
# 仓库未包含 gradle-wrapper.jar（二进制文件），首次构建先生成 wrapper：
gradle wrapper --gradle-version 9.1.0
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

也可以直接用 Android Studio 打开项目导入构建。

> 说明：仓库中的启动图标为矢量版叶子图标；作者自用版的插画图标未随仓库发布。

## 数据与隐私

- 习惯、记录、签到数据保存在应用私有目录 `happy_data/` 下
- WebDAV 凭据加密存储，且已从系统自动备份中排除
- 导出文件通过系统文件选择器保存到你指定的位置

## 更新日志

- **v4.1**（2026-12-26）：修复 WebDAV 备份 403（建目录时不再对服务器自带路径如坚果云 `/dav` 发 MKCOL，只有 401 才判定为密码错误）；修复 release 构建（关闭 AGP 9 资源优化，避免 ARM 环境产出缺 manifest 的空壳包）；修复 backup rules 的 lint 错误。数据格式与旧版完全兼容。
- **v4.0**：全面重写——今天页、深色/动态色、自适应导航、即时保存、习惯编辑排序、统计热力图、存储可靠性加固、WebDAV 改版与密码加密、单元测试。

## 许可证

[MIT](LICENSE)
