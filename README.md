# Mementide Plus（念汐）

<img src="docs/icon.png" width="96" alt="Mementide Plus" />

**轻量、纯本地的习惯打卡与纪念日 Android App。** 无账号、无社交、无云同步——数据只存在你的手机里。

> 「打卡三天，然后就没有然后了。」
> 我们不劝你，我们记账。

## 界面

![今日](docs/screenshots/home.jpg)

| ① 打卡 | ② 提醒 | ③ 记录 | ④ 契约 |
| :---: | :---: | :---: | :---: |
| ![打卡](docs/screenshots/feature-1-checkin.jpg) | ![提醒](docs/screenshots/feature-2-reminder.jpg) | ![记录](docs/screenshots/feature-3-stats.jpg) | ![契约](docs/screenshots/feature-4-contract.jpg) |

> 功能图为设计示意，实际界面以 App 内为准。

## 它是什么

- **打卡**：整张卡片点一下即打卡，再点取消；支持补录任意历史日期与连续天数（streak）。
- **纪念日**：每年 / 每月 / 不重复，阳历 / 农历，自动显示「还有 N 天 / 就是今天 / 已过 N 天」。
- **统计**：打卡热力图（按周）；总打卡、进行中习惯、最长连续天数；每个习惯的连续 / 总完成 / 本周完成。
- **提醒**：每日定时通知，可在通知里直接打卡，不用打开 App。
- **契约**：把习惯升级成契约，自己定周期、每周最低次数与「押金」金额；7 天冷静期内可撤回，之后按周结算、留痕。
- **应用锁**：可选，4 位 PIN，加盐 SHA-256 只存本机。
- **备份**：全部数据可导出 / 导入 JSON，纯本地，不上传。
- **诊断日志**：崩溃与关键异常自动记录在本机，可导出文本反馈问题。
- **外观**：跟随系统 / 浅色 / 深色，可自定义背景图。

## 下载

- Gitee：[Releases](https://gitee.com/Reverigma/Mementide-Plus/releases)
- GitHub：[Releases](https://github.com/Reverigma/Mementide-Plus/releases)
- 当前版本：**v0.5.62**（Android 8.0 / API 26 及以上）

应用内「设置 → 检查更新」读取仓库根目录的 [`latest.json`](https://gitee.com/Reverigma/Mementide-Plus/raw/main/latest.json) 获取最新版本，仅在手动检查时联网。

> 安装提示：v0.5.52 更换过 applicationId 与发布签名，`com.reverigma.habittrack` 的旧版本无法覆盖升级，请先导出备份再卸载重装。

## 隐私

全部数据保存在本机的 Room 数据库与私有目录中。App 不申请账号，不做统计埋点，不上传任何内容；仅「检查更新」在你手动触发时访问更新源以查询版本、下载 APK。

## 技术栈

- Kotlin + Jetpack Compose (Material 3)
- MVVM + Hilt
- Room（本地持久化）
- Navigation Compose；AlarmManager + 广播接收器（提醒与通知内打卡）
- 构建：Gradle 8.7 / AGP 8.5 / Kotlin 1.9.22；release 开启 R8 与 Baseline Profile

## 构建与测试

```bash
./gradlew assembleRelease     # 产出 app/build/outputs/apk/release/app-release.apk
./gradlew testReleaseUnitTest # 单元测试
```

发布签名凭据来自 `local.properties`，不入库。

## 许可

[MIT](LICENSE.md) © 2026 幻之谜梦Reverigma
