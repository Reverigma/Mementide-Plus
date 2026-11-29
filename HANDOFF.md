# Mementide Plus — 交接文档

> 最后更新：v0.5.54（已发布到 Gitee，`latest.json` 指向 v0.5.54）
> 上一任 agent 的交接说明。请从第 3、9 节开始读——**构建方式**和**踩过的坑**最容易浪费时间。

---

## 0. 一分钟速览

| 项 | 值 |
|---|---|
| 是什么 | 打卡 / 习惯追踪 App，现含「强制自律契约（押金→捐款）」层 |
| 仓库（源码真源） | `/home/dhx/dev/Mementide-Plus`（WSL，git 分支 `main`） |
| 语言/栈 | Kotlin + Jetpack Compose + Material 3、Hilt、Room、Navigation Compose |
| applicationId | `com.reverigma.mementideplus` |
| namespace | `com.reverigma.mementideplus` **v0.5.52 起两者一致** |
| 当前版本 | versionCode **60** / versionName **0.5.54** |
| 构建 | `bash /home/dhx/dev/wsl-build.sh assembleRelease` |
| 分发 | `C:\Users\yssy\WorkBuddy\test\MementidePlus\apk\MementidePlus-vX.Y.Z.apk` |
| 发布 | Gitee（已用）；GitHub（未推，网络不通） |
| 设备 | MuMu 模拟器，900×1600 @320dpi（多显示器，见 8.2） |

---

## 1. 这个 App 是什么

- **打卡层（原有）**：习惯/记录/纪念日/统计/设置 + 桌面小组件
- **强制自律层（v0.5.52 改版）**：契约 = 习惯的「限时强化模式」，必须绑定习惯；
  创建（名称/每周次数/押金/随机公益机构/协议）→ 7 天冷静期 → 二次确认激活（冻结押金）→
  每日打卡（可选图/文，同日覆盖，**无验证码/无 GPS/无作废**）→
  周期结束按平均每周次数判定（或缺席≥3 周提前判负）→ 成功退回押金 / 失败捐款 + 证书
- 「失败率」由 **App 自己的打卡数据**算出（`FailureRateRepository`），用于建议押金档位

---

## 2. 当前状态

- v0.5.52 相关提交（`git log --oneline` 看全部）：

```
505e998 fix: 放弃契约/全屏返回/分享安装包刷新，切换新包名与发布签名
c0fdf6a feat: 契约改为习惯强化模式，移除验证码/GPS 校验 (v0.5.52)
375128c feat: 分享软件 + 修复 FileProvider authority 崩溃隐患 (v0.5.51)
```

- v0.5.53 已发布到 Gitee（Release + APK 附件），`latest.json` 指向 `v0.5.53`
- 仓库里 `.gitignore`/`LICENSE`/`README`/`gradlew*`/`build.gradle`/`settings.gradle`/
  `gradle.properties`/`gradle/wrapper/*` 属于纯 CRLF 噪音改动，**一直不提交**

---

## 3. 开发环境与构建（**最重要**）

### 3.1 为什么不能在 WSL 里直接 `./gradlew`

Gradle 会对项目文件做 mmap 哈希；在 SMB/`\\wsl$` 网络盘上 Windows 抛
`java.io.IOException: 参数不正确`。**构建必须在 Windows NTFS 本地盘执行**。

### 3.2 正确姿势（已封装成脚本）

```bash
bash /home/dhx/dev/wsl-build.sh assembleRelease   # 或 assembleDebug 等
```

脚本做的事：
1. `rsync` WSL 源码 → NTFS 镜像 `/mnt/c/Users/yssy/WorkBuddy/test/MementidePlus/mp-wsl-build`
   （排除 `.git`、`app/build` 等）
2. 用 cmd 跑镜像里的 `gradlew.bat`，`JAVA_HOME=C:/Users/yssy/.workbuddy/binaries/androidbuild/jdk-17.0.13+11`
3. 把 APK 回传到 WSL 仓库 `app/build/outputs/apk/release/app-release.apk`
4. 以 `BUILD_EXIT=0` 表示成功；失败时 `build_log.txt` 在镜像根目录

> 脚本会先 `rm` 掉镜像里的 release APK，所以 **`assembleDebug` 之后 release APK 会不存在**，需要时重新 `assembleRelease`。

### 3.3 离线约束

无外网（GitHub API 不通、Gitee 有时通）。**依赖已缓存**，不要改依赖版本，否则可能拉不下来。
构建 SDK 在 `C:/Users/yssy/.workbuddy/binaries/androidbuild/sdk`。

### 3.4 签名

`app/build.gradle` 从 `local.properties` 读：
```
HT_KEYSTORE_FILE=C:/Users/yssy/Documents/release-keys/mementide-release.jks
HT_KEYSTORE_PASSWORD=<见同目录 README-凭据.txt>
HT_KEY_ALIAS=mementide
HT_KEY_PASSWORD=<见同目录 README-凭据.txt>
```

- v0.5.52 起改用**全新签名密钥**（RSA 2048 / PKCS12 / validity 10000 天），证书 SHA-256
  `de6e4dc2aa0de7371bf3757b504629d46106164783cf20b9e52dff35dfe5abad`，与 ≤v0.5.51（`d9c4b1fd…de8f`）不是同一把钥匙。
- 2026-11-29：GitGuardian 报告历史提交中的 `HANDOFF.md` 曾含明文 storePassword，已轮换 keystore 口令
  （仅改口令，密钥与证书指纹不变，老版本仍可覆盖升级）；`local.properties` 与仓库外 `README-凭据.txt` 已同步，旧口令作废。
- keystore 与口令说明放在仓库**外**：`C:\Users\yssy\Documents\release-keys\`。
  **不要**放进 repo、交接包或任何压缩包；口令只写在那里，别抄进文档。
- 旧 `habittrack.keystore` 已随交接包外泄（就在线上发布包内），必须停用。
- 因签名与 applicationId 同时变更，老用户**无法覆盖升级**，需卸载重装（旧数据不继承）。

---

## 4. 发布流程与硬性约定

### 4.1 约定（**必须遵守**）

1. 每次改代码 → `versionCode` **+1**、`versionName` **第三位 +1**（如 0.5.51 → 0.5.52）
2. 同步更新仓库根 `latest.json` → `{"tag_name": "vX.Y.Z"}`
   （**只在该版本真正发布后**才改；未发布的版本不要提前写进去）
3. APK 命名 `MementidePlus-vX.Y.Z.apk`（**不要 `-release` 后缀**），放到
   `C:\Users\yssy\WorkBuddy\test\MementidePlus\apk\`
4. Release 标题 `Mementide Plus vX.Y.Z`
5. Release 正文 = **只写相对上一个已发布版本的增量**（可参考上一版 Release 的写法；仓库里没有固定模板文件）
6. **不要删除旧版本**（APK 与 Release 都保留）
7. 同时发 GitHub + Gitee（GitHub 目前因网络未通，见第 8 节）
8. 提交作者固定 `yssy <a3310222736@163.com>`

### 4.2 发布命令（Gitee）

```bash
cd /home/dhx/dev/Mementide-Plus
TOKEN=<Gitee 私人令牌，向用户索取>
URL="https://Reverigma:$TOKEN@gitee.com/Reverigma/Mementide-Plus.git"
export GIT_TERMINAL_PROMPT=0
git push "$URL" main
git push "$URL" refs/tags/vX.Y.Z
```

建 Release + 传 APK（Gitee API 有两个坑，见第 9 节）：

```bash
API="https://gitee.com/api/v5/repos/Reverigma/Mementide-Plus/releases"
curl -sS -X POST "$API" \
  --data-urlencode "access_token=$TOKEN" \
  --data-urlencode "tag_name=vX.Y.Z" \
  --data-urlencode "name=Mementide Plus vX.Y.Z" \
  --data-urlencode "body@docs/release_body_vXXXX.md" \
  --data-urlencode "target_commitish=main" \
  --data-urlencode "prerelease=false"
# 拿到 id 后（token 放 query，file 用 -F）：
curl -sS -X POST "$API/<id>/attach_files?access_token=$TOKEN" \
  -F "file=@/mnt/c/.../apk/MementidePlus-vX.Y.Z.apk"
```

---

## 5. 代码地图

```
app/src/main/java/com/reverigma/mementideplus/
├─ MainActivity.kt            Compose 入口：主题注入、NavHost、底部导航/FAB 覆盖层
│                             路由：today / anniversary / stats / settings
│                                   contract / contracts / evidence/{id}
│                             契约相关为「全屏 flow」→ 隐藏底栏与 FAB（isFlowRoute）
├─ data/
│  ├─ model/                  Habit, HabitRecord, Anniversary, Contract, EvidenceRecord, CharityPool
│  ├─ dao/                    Room DAO
│  ├─ db/AppDatabase.kt       Room 版本 + 手写迁移（当前 version = 9）
│  ├─ repo/                   Habit/Anniversary/Contract/Evidence/FailureRate Repository
│  ├─ service/                ContractEngine(判定规则), PaymentGateway(桩), TimeProvider(NTP 桩),
│  │                          ContractNotifier(失败前3天预警)
│  └─ settings/AppSettings.kt DataStore/SharedPreferences 封装（主题、背景图、更新源…）
├─ ui/
│  ├─ theme/                  Theme.kt(浅/深色板), ThemeUtils.kt(vividVariant)
│  ├─ components/             AppCard / AppFab / ActionButton / JournalDock(底栏) /
│  │                          PaperBackground / AppBackground / DockClearance
│  ├─ home|anniversary|stats|settings|contract|lock/
│  └─ …
├─ util/                      UpdateChecker(Gitee/GitHub 更新源), AppShare(分享软件),
│                              AchievementShare, CertificateGenerator, EvidenceUtils, …
└─ widget/                    桌面小组件
```

### 5.1 界面风格（**单一风格**）

v0.5.50 起**只有「安卓原生（Material 3）」**，磨砂玻璃已废弃删除。
- 卡片 = `AppCard`（M3 `Surface`，`tonalElevation = 0` + 阴影，底色 `surface`）
- 悬浮按钮 = `AppFab`（M3 FAB，底色 `primary.vividVariant()`）
- 主按钮 = `ActionButton`（M3 填充 `Button`，同提亮色）
- 底栏 = `JournalDock`（M3 `NavigationBar`，选中指示器刻意改成 `primaryContainer`）
- 背景 = 主题纯色（`paperBackgroundModifier()`）
- 配色（`Theme.kt`，深色参考 Clash Verge）：
  - 浅色 = 冷灰白页面底 `#F0F4F8` + 纯白卡片 + 天青蓝 `#0D68B4` 强调 + 近黑文字
  - 深色 = 近黑 `#17181A` + 石墨卡片 `#212327` + 天青 `#35BDFF`，绿色只做成功态
  - 浅色的启动底色同步在 `res/values/themes.xml`（改主背景色时别忘一起改，否则启动会闪一下旧色）
  - 习惯 / 纪念日的默认色与可选色板是冷色系（默认 `#1F7FD0`），
    定义在 `AddHabitDialog` / `AddAnniversaryDialog` / `Habit.kt` / `Anniversary.kt`；
    **只改默认值，不回写已有数据**（老用户之前选的暖色保留，颜色存在 `colorInt` 列里）

---

## 6. 数据库与迁移（**别搞坏用户数据**）

- Room，`AppDatabase` 当前 **version = 11**
- 迁移：`MIGRATION_2_3 … MIGRATION_10_11`（都在 `AppDatabase.companion` 里，**手写**）
- `DatabaseModule` 里注册：`addMigrations(..., MIGRATION_10_11)` + `fallbackToDestructiveMigration()`
  ⚠️ 有 destructive 兜底，**漏写迁移会静默清空用户数据**（所以务必手写并注册）
- 已开启 schema 导出（`app/build.gradle` **顶层**）：
  ```groovy
  ksp { arg('room.schemaLocation', "$projectDir/schemas") }
  ```
  构建后到 `mp-wsl-build/app/schemas/com.reverigma.mementideplus.data.db.AppDatabase/<版本>.json`
  取 `createSql`，**逐字段照抄**写迁移，才能与 Room 期望结构一致。

---

## 7. 最近改动历史（v0.5.45 → v0.5.53）

| 版本 | 内容 |
|---|---|
| v0.5.45 | 把原独立 App「平台B」的契约/押金层**并入主 App**；Room v7→v8 新增 contracts/evidence_records（手写迁移，实测老数据保留） |
| v0.5.46 | 修「各页亮度不一致」：原生卡片底色从 `CardDefaults` 默认（落到 SurfaceVariant，比背景暗 11.5）改为显式 `surfaceContainerLow` |
| v0.5.47 | 配色体检+优化：描边对比度 1.71→3.01、深色改暖调、**系统栏跟随 App 模式**、习惯色板由 Tailwind 亮色→主题暖色（DB v8→v9 迁移已有数据） |
| v0.5.48 | 底栏选中胶囊 鼠尾草绿 → 品牌浅朱砂 |
| v0.5.49 | 卡片/按钮提亮：卡片底色→`surface`（注意 M3 `Card` 的 elevation 会叠 surfaceTint 色调，改用 `Surface` + `tonalElevation=0`）；按钮底色用 `primary.vividVariant()` |
| v0.5.50 | **抛弃磨砂玻璃**，只留安卓原生；删除设置里的「界面风格」卡片；**失败率改为本地按打卡数据计算**（原来是打开文件管理器导入 JSON，而 App 根本没有导出功能） |
| v0.5.51 | 新增「分享软件」（分享下载链接 / 分享已下载的安装包）；修复 `AchievementShare` 的 FileProvider authority 写错（**必崩**） |
| v0.5.52 | 契约改版为「习惯强化模式」：必须绑定习惯、自定义每周次数、**删除验证码/GPS/参照物/作废逻辑**，打卡即习惯打卡；Room v9→v10；首页卡片内联契约状态；契约/打卡页改为全屏流程。**同时换新签名 + applicationId 改为 `com.reverigma.mementideplus`**。修：pending「放弃契约」无效、全屏页漏出底栏/FAB、全屏页无返回出口、已完成步骤无退出按钮、`activate()` 可重复冻结押金、设置页「分享安装包」按钮下载后不出现。创建不再给「建议押金」卡片（契约想建就建），改为底部一句按最近 30 天打卡数据生成的激励/警醒；押金支持自定义（1–100000）；首页打卡不再有勾选框/对勾，整张卡片点一下即打卡（再点撤销），已打卡用名称划线与置灰表示；今日页 FAB 直接新建习惯，契约入口统一为习惯 ⋮ 菜单的「升级为契约」；取消/放弃契约成功后在首页弹一句嘲讽 Toast（冷静期取消 1 句、7 天后放弃 2 句；同阶段历史撤回次数越多文案越狠：1 次温和 → 2–3 次点名次数 → ≥4 次最狠。次数由 `contracts` 里 `verdictAt` 与 `coolEndAt` 比较统计，无需新字段）；删除习惯时若仍挂着 cooling/pending/active 契约则拒绝删除并嘲讽（高级模式同样无效），必须先取消契约降回普通习惯；同理，存在未结束契约时「恢复备份」也会被拒绝（防止用旧备份覆盖掉契约）。另：每日提醒改为按数据生成文案（契约剩余天数 > 快断的连续天数 > 昨天漏打 > 默认），并附带最多 3 个「顺手打卡」通知按钮（有进行中契约时写证据，否则写习惯记录）；契约履历弹窗顶部新增「累计撤回：冷静期 N 次 · 冷静期后 M 次」 |
| v0.5.54（基于 0.5.53） | **契约操作改为长按语义**：去掉卡片 ⋮ 菜单；普通习惯长按卡片＝立契（按住 500ms 描边合拢 + 振感，中途松手取消），已立契长按＝翻开「契约纸」底部面板（魔法阵火漆印、条款、本周进度、最近 7 天点阵、附凭证/认输/取消/履历）。契约态卡片：描边转契约色 + 头像右下角挂魔法阵角标 + 「本周 X/Y」进度条。高级模式第三格：无契约＝删除，有契约＝认输（红旗图标）。**反悔统一叫「认输」**：待确认＝撤销无损失、冷静期＝押金全退但记一笔、进行中＝押金捐出契约失败；确认框按阶段说明代价，动画仍是契约纸裂开 + 作废章 + 720ms 后执行；面板底部按钮、进度提示、契约创建页文案同步统一。**契约补录改为只许撤回**：`setDoneForDate` 与 `BackfillDateDialog` 双重拦截，契约中的习惯只能把「过去已完成的日期」改成未完成，不能把未完成补成已完成，当天也不能改；撤回时同步删除 `evidence_records`。另：DatePicker 日期换算改用 UTC（修掉默认选中"昨天"）；启动图标换成用户设计的新图标；契约印章统一用 `drawable-nodpi/contract_sigil.png`（用户提供的魔法阵） |
| v0.5.53 | **浅色主题改为冷白控制台**（Clash Verge 风格：页面 `#F0F4F8` 冷灰白 + 纯白卡片 + 天青蓝 `#0D68B4` 强调，文字近黑；启动底色同步 `themes.xml`）。习惯/纪念日默认色与可选色板换成冷色系（默认 `#1F7FD0`），**Room v10→v11 把旧暖色板一律刷成新冷色板（用户自选的颜色也覆盖）**。契约创建页「每周最低打卡次数」由 1–7 胶囊改为滑动条（原胶囊行溢出，6/7 次显示不出来也点不到） |

---

## 8. 已知问题 / 待办

### 8.1 已在设备上验证过的点（v0.5.52 / v0.5.53）

- v0.5.53：浅色主题渲染正常（冷灰白底 + 白卡片 + 蓝 FAB/底栏选中）；**Room v10→v11 迁移实测生效**
  （`PRAGMA user_version=11`，朱砂 `-4896469`→天青 `-14712880`，陶土 `-3905985`→深蓝 `-15898444`，
  数据未丢，未触发 destructive 兜底）

- 安装/启动/首页渲染正常（新包名、新证书 `de6e4dc2…`、versionCode 58）
- 契约创建全流程（名称→押金→公益→协议→DONE），DONE 步骤有「完成」按钮可回首页
- 契约页/打卡页均为全屏（底栏与 FAB 已隐藏），左上角「返回」可用
- pending 契约点「放弃契约」生效：卡片恢复普通打卡态，押金退回，
  且「契约履历」里留下「已取消 · 押金 100 元 · 日期」记录
- 设置页「界面风格」卡片确认已消失
- 契约创建页：无「参考打卡记录」卡片，底部出现一句按打卡数据的提示；押金快捷档 + 自定义金额同步正常
- 进行中契约在首页与习惯一致：点整张卡片即打卡并计入完成数，再点撤销（同时删除当日证据与关联习惯记录）
- 首页没有任何勾选框/对勾，已打卡用名称划线与置灰表示；今日页 FAB 直接进「添加习惯」，不再弹二选框

**未验证**：设置页「分享安装包」按钮（需真的下载过更新包才会出现，见 8.4）；
「分享下载链接」的分享面板；真机（非模拟器）表现。

### 8.2 MuMu 模拟器输入异常（已定位绕过办法）

- `adb devices` 显示 `127.0.0.1:16384`、`5555`、`7555` —— **三者是同一台设备**
  （`android_id` 都是 `e55adddcb54f1d32`，model `2211133C`，900×1600 @320）
- 现象：`input tap` / `input motionevent` 打过去，App 会退到桌面；
  `uiautomator dump` 出来的底栏坐标（设置 `[768,1534][818,1570]`）看着是对的
- 线索：`dumpsys display` 有 **Display 0/5/6/7/8 多个显示器**，日志里出现过 `displayId=3`，
  而 `input` 默认打给 display 0 → 很可能要加 `-d <displayId>`：
  ```
  adb shell input -d <id> tap <x> <y>
  ```
- 另一条线索：`dumpsys activity activities | grep habittrack` 里同时出现 `displayId=0/6/7`
- **实测可用的绕过办法（v0.5.52 验证过）**：
  1. `adb shell dumpsys display` 里找 `mumuscreenXXX` 那几块屏，记下 **logical displayId**
     （常见 0=桌面，2=mumuscreen001 …）
  2. `adb shell dumpsys SurfaceFlinger --display-id` 拿同一块屏的**物理 token**（一长串数字）
  3. 截图 `screencap -p -d <物理 token>`；点击 `input -d <logical id> tap <x> <y>`
     （坐标按 900×1600 物理像素算，截图是 576×1024 缩略图时缩放比 1.5625）
  4. 分别截 `mumuscreen000/001/…`，看哪张是 App，就用那块屏的 id
- 坑：**模拟器重启后 MuMu 会重新编号显示器**（001/002 变成 004/005），旧 token 截图直接
  `Failed to take screenshot. Status: -2`，必须重新查。
- 坑：`uiautomator dump` 退出时偶发 `Fatal signal 11 ... Shutdown thread`，不影响结果。
- 坑：偶发 `dropping inconsistent event` 导致点击无效，重发一次即可。
- 注意：App 进程稳定、无 FATAL 日志，**不是 App bug**。

### 8.3 功能桩（离线不可实现，接口已留）

- `PaymentGateway`（hold/release/donate）= 本地桩，未接支付宝/微信
- `TimeProvider`（NTP）= 用系统时间，未接真实时间源
- `ContractNotifier` = 仅 App 通知，短信通道未接
- v0.5.52 起**没有验证码/GPS/参照物/图片比对**：打卡天然有效，只统计次数。
  `contracts` 表里的 `refLat/refLng/refNote/voidCount/goalType/goalValue` 是保留列（不再读写）。
  这意味着「打卡防作弊」在这版是**主动放弃**的，别以为漏了实现。

### 8.4 其它

- GitHub Release **未发布**（网络不通）；`git remote` 里 `origin` 已配置
- 跨天时「今日」页标签不自动刷新（App 长期停留前台跨过零点的情况）
- 「分享安装包」按钮只有 `filesDir/share/mementide-update.apk` 存在时才出现（即真的下载过更新包），
  没有时按钮不显示是正常行为
- `ContractListScreen` / `ContractListViewModel` 自 v0.5.52 起已无人调用（契约管理并入首页），
  属死代码，下次清理可删
- **应用内更新必然触发「安装未知应用」权限与厂商红色警告**（Android 8+ 对非商店 APK 的硬限制）。
  现状：`SettingsScreen` 在 `canRequestPackageInstalls()` 为 false 时跳
  `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES`，授权后 `installDownloadedApk()` 唤起系统安装器；
  小米/OPPO/vivo 等 ROM 在设置页和安装器各弹一次红警。此环节**无法在应用内绕过**——
  即便移除 `REQUEST_INSTALL_PACKAGES` 改走浏览器下载，安装时系统照样警告（APK 非商店来源）。
  彻底消除只能上架应用商店。**决策（2026-11-17）：暂不改实现，仅记录**；将来要处理时三条路：
  ① 安装前加「自签名应用、系统提示属正常」说明；② 改为浏览器/Gitee 下载页（移除安装权限）；
  ③ 上架国内应用商店。

---

## 9. 踩过的坑（务必读，能省很多时间）

1. **包名与 FileProvider authority**
   v0.5.52 起 `applicationId == namespace == com.reverigma.mementideplus`，
   FileProvider authority 是 `com.reverigma.mementideplus.fileprovider`（与 `AppShare.AUTHORITY` 一致）。
   ≤v0.5.51 时两者不同（habittrack / mementideplus），用 `"${context.packageName}.fileprovider"`
   拼 authority 会直接崩——**保持用 `AppShare.AUTHORITY` 常量**，别改成拼 packageName。
2. **契约页是全屏路由，底栏隐藏靠前缀匹配**
   `contract` 路由注册为 `"contract?habitId={habitId}&name={name}"`，`currentRoute` 拿到的是带参数的
   模板串。用 `currentRoute == "contract"` 判断永远为 false（v0.5.52 修过这个 bug），必须 `startsWith("contract")`。

3. **M3 组件的"隐藏"默认色**
   - `CardDefaults.cardColors()` 默认底色会落到 `SurfaceVariant`（比背景暗一大截）
   - `Card` 的 `elevation` 会按高度叠一层 `surfaceTint`(=primary) 色调，把 `surface` 压暗
   - `NavigationBarItem` 默认选中指示器是 `secondaryContainer`（本主题=鼠尾草绿）
   要精确控制就显式指定颜色 / 用 `Surface(tonalElevation = 0)`。

4. **`ksp { arg(...) }` 必须放 `app/build.gradle` 顶层**
   放进 `dependencies {}` 会报 `Cannot convert the provided notation to an object of type Dependency`。

5. **Gitee API**
   - 建 Release **必须带 `target_commitish`**，否则 `target_commitish is missing`
   - 传附件：`access_token` 必须放 **query**，文件用 `-F "file=@..."`；
     混用 `--data-urlencode` 与 `-F` 会失败（请求体类型冲突）
   - 中文 body 用 `--data-urlencode "body@文件路径"`（`@` 读文件）

6. **adb shell 里传 SQL 会被吞引号**
   用文件：`printf 'SQL' > /tmp/x.sql` → `adb push` → `run-as <pkg> sqlite3 db < /data/local/tmp/x.sql`
   （`run-as` 需要 **debuggable** 包，release 包不行 → 要验证 DB 就装 `assembleDebug`）

7. **release 包不能 `run-as`**；且 debug/release 签名不同，互相覆盖安装要先卸载。
   想直接往 DB 里造 pending/active 契约来验证 —— 没 root 做不到，
   可以走 App 自己的「设置 → 数据备份 → 导入备份」：把构造好的 JSON（含 habits/contracts）push 到
   `/sdcard/Download/`，用系统文件选择器导入即可（v0.5.52 就是这样验证 pending/active 的）。

8. **安装完必须重开 App**（安装会杀进程），否则看到的还是旧画面——上一任 agent 因此
   被用户质疑过两次"是不是没装"。

9. **MuMu 的 adb 端口** `16384/5555/7555` 是同一台设备，别当成三台。

---

## 10. 常用命令速查

```bash
# 构建
bash /home/dhx/dev/wsl-build.sh assembleRelease
bash /home/dhx/dev/wsl-build.sh assembleDebug      # 需要 run-as 查库时装这个

# 构建日志（失败时）
grep -n "^e: " /mnt/c/Users/yssy/WorkBuddy/test/MementidePlus/mp-wsl-build/build_log.txt

# 设备
ADB="/mnt/c/Users/yssy/.workbuddy/binaries/androidbuild/sdk/platform-tools/adb.exe"
$ADB connect 127.0.0.1:16384
$ADB -s 127.0.0.1:16384 install -r 'C:\Users\yssy\WorkBuddy\test\MementidePlus\mp-wsl-build\app\build\outputs\apk\release\app-release.apk'
$ADB -s 127.0.0.1:16384 shell am start -n com.reverigma.mementideplus/com.reverigma.mementideplus.MainActivity
# 多显示器：先查 id / token，再按屏截图与点击（见 8.2）
$ADB -s 127.0.0.1:16384 shell dumpsys SurfaceFlinger --display-id
$ADB -s 127.0.0.1:16384 shell screencap -p -d <物理token> /sdcard/shot.png
$ADB -s 127.0.0.1:16384 shell input -d <logicalId> tap <x> <y>
$ADB -s 127.0.0.1:16384 shell uiautomator dump /sdcard/ui.xml && $ADB -s 127.0.0.1:16384 shell cat /sdcard/ui.xml

# 发布产物
cp /mnt/c/.../mp-wsl-build/app/build/outputs/apk/release/app-release.apk \
   /mnt/c/Users/yssy/WorkBuddy/test/MementidePlus/apk/MementidePlus-vX.Y.Z.apk

# 版本号
grep -E "versionCode|versionName" app/build.gradle
```

---

## 11. 给下一任 agent 的建议起手式

1. 先读本文件第 3、9 节，把构建跑通一次（`bash /home/dhx/dev/wsl-build.sh assembleRelease`）
2. 装到模拟器，按 8.2 的 `-d` 办法驱动 UI；重点看首页契约卡片（冷静期/待确认/进行中三种态）
3. 发布 v0.5.52 前先确认：新签名包能在真机安装、`latest.json` 与 Release 一致
4. 再决定做哪块：真实支付/后端接入、契约打卡防作弊（这版是主动不做）、GitHub 同步发布、或继续打磨 UI
