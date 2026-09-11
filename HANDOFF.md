# Mementide Plus — 交接文档

> 最后更新：v0.5.51（commit `375128c`，分支 `main`）
> 上一任 agent 的交接说明。请从第 3、9 节开始读——**构建方式**和**踩过的坑**最容易浪费时间。

---

## 0. 一分钟速览

| 项 | 值 |
|---|---|
| 是什么 | 打卡 / 习惯追踪 App，现含「强制自律契约（押金→捐款）」层 |
| 仓库（源码真源） | `/home/dhx/dev/Mementide-Plus`（WSL，git 分支 `main`） |
| 语言/栈 | Kotlin + Jetpack Compose + Material 3、Hilt、Room、Navigation Compose |
| applicationId | `com.reverigma.habittrack` ⚠️ |
| namespace | `com.reverigma.mementideplus` ⚠️ **两者不同，很重要** |
| 当前版本 | versionCode **57** / versionName **0.5.51** |
| 构建 | `bash /home/dhx/dev/wsl-build.sh assembleRelease` |
| 分发 | `C:\Users\yssy\WorkBuddy\test\MementidePlus\apk\MementidePlus-vX.Y.Z.apk` |
| 发布 | Gitee（已用）；GitHub（未推，网络不通） |
| 设备 | MuMu 模拟器，900×1600 @320dpi |

---

## 1. 这个 App 是什么

- **打卡层（原有）**：习惯/记录/纪念日/统计/设置 + 桌面小组件
- **强制自律层（v0.5.45 并入）**：契约创建（目标/押金/随机公益机构/协议）→ 7 天冷静期 →
  二次确认激活 → 证据上传（每日 4 位验证码 + 视频 SHA-256 + GPS 同城 + 参照物）→
  规则判定（每周<3 次 / 缺席≥3 周 / 作废≥3 次 → 判负）→ 成功退回押金 / 失败捐款 + 证书
- 「失败率」由 **App 自己的打卡数据**算出（`FailureRateRepository`），用于建议押金档位

---

## 2. 当前状态

- 分支 `main` 干净（`git status` 里若干 " M" 只是 CRLF 换行噪音，`git diff --ignore-all-space` 为空）
- 最近 6 个提交：

```
375128c feat: 分享软件 + 修复 FileProvider authority 崩溃隐患 (v0.5.51)
46ce57c refactor: 只保留安卓原生风格 + 失败率改为本地计算 (v0.5.50)
d582eb8 style: 卡片与按钮提亮（v0.5.49）
f6ecfda fix(ui): 安卓原生底栏选中胶囊由鼠尾草绿改为品牌浅朱砂 (v0.5.48)
dde921e style: 配色体检与优化（对比度/暖调深色/主题化色板/系统栏）v0.5.47
58688e8 fix(ui): 修复各页亮度不一致——安卓原生卡片底色取错角色 (v0.5.46)
```

- Gitee 最新 Release：`v0.5.51`（含 APK）。远端 tags 到 v0.5.51。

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
HT_KEYSTORE_FILE=C:/Users/yssy/WorkBuddy/test/MementidePlus/MementidePlusApp/habittrack.keystore
HT_KEYSTORE_PASSWORD=Ht#2024reverigma
HT_KEY_ALIAS=habittrack
HT_KEY_PASSWORD=Ht#2024reverigma
```

---

## 4. 发布流程与硬性约定

### 4.1 约定（**必须遵守**）

1. 每次改代码 → `versionCode` **+1**、`versionName` **第三位 +1**（如 0.5.51 → 0.5.52）
2. 同步更新仓库根 `latest.json` → `{"tag_name": "vX.Y.Z"}`
3. APK 命名 `MementidePlus-vX.Y.Z.apk`（**不要 `-release` 后缀**），放到
   `C:\Users\yssy\WorkBuddy\test\MementidePlus\apk\`
4. Release 标题 `Mementide Plus vX.Y.Z`
5. Release 正文 = **只写相对上一个已发布版本的增量**（模板见 `docs/release_body_v05*.md`）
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

---

## 6. 数据库与迁移（**别搞坏用户数据**）

- Room，`AppDatabase` 当前 **version = 9**
- 迁移：`MIGRATION_2_3 … MIGRATION_8_9`（都在 `AppDatabase.companion` 里，**手写**）
- `DatabaseModule` 里注册：`addMigrations(..., MIGRATION_8_9)` + `fallbackToDestructiveMigration()`
  ⚠️ 有 destructive 兜底，**漏写迁移会静默清空用户数据**（所以务必手写并注册）
- 已开启 schema 导出（`app/build.gradle` **顶层**）：
  ```groovy
  ksp { arg('room.schemaLocation', "$projectDir/schemas") }
  ```
  构建后到 `mp-wsl-build/app/schemas/com.reverigma.mementideplus.data.db.AppDatabase/<版本>.json`
  取 `createSql`，**逐字段照抄**写迁移，才能与 Room 期望结构一致。

---

## 7. 最近改动历史（v0.5.45 → v0.5.51）

| 版本 | 内容 |
|---|---|
| v0.5.45 | 把原独立 App「平台B」的契约/押金层**并入主 App**；Room v7→v8 新增 contracts/evidence_records（手写迁移，实测老数据保留） |
| v0.5.46 | 修「各页亮度不一致」：原生卡片底色从 `CardDefaults` 默认（落到 SurfaceVariant，比背景暗 11.5）改为显式 `surfaceContainerLow` |
| v0.5.47 | 配色体检+优化：描边对比度 1.71→3.01、深色改暖调、**系统栏跟随 App 模式**、习惯色板由 Tailwind 亮色→主题暖色（DB v8→v9 迁移已有数据） |
| v0.5.48 | 底栏选中胶囊 鼠尾草绿 → 品牌浅朱砂 |
| v0.5.49 | 卡片/按钮提亮：卡片底色→`surface`（注意 M3 `Card` 的 elevation 会叠 surfaceTint 色调，改用 `Surface` + `tonalElevation=0`）；按钮底色用 `primary.vividVariant()` |
| v0.5.50 | **抛弃磨砂玻璃**，只留安卓原生；删除设置里的「界面风格」卡片；**失败率改为本地按打卡数据计算**（原来是打开文件管理器导入 JSON，而 App 根本没有导出功能） |
| v0.5.51 | 新增「分享软件」（分享下载链接 / 分享已下载的安装包）；修复 `AchievementShare` 的 FileProvider authority 写错（**必崩**） |

---

## 8. 已知问题 / 待办

### 8.1 未完成的验证（**优先**）

- **v0.5.50 / v0.5.51 尚未在设备上目视确认**。构建通过（编译/Hilt/Room schema 均 OK），
  但上一任 agent 收尾时 MuMu 出现「输入事件打到 display 0」的问题，无法点击底栏进入设置页。
  见 8.2。
- 待验证点：设置页「分享软件」卡片是否正常；点「分享下载链接」是否弹出分享面板；
  「界面风格」卡片确认已消失（此项已用 uiautomator dump 确认过了 ✅）

### 8.2 MuMu 模拟器输入异常（未解决）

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
- 建议：先 `dumpsys display` 找到 App 所在 display，再 `input -d <id>`；或直接在 MuMu 窗口里用鼠标验证
- 注意：**早期同一 session 里 tap 是正常的**（整个契约流程都用 tap 驱动过），所以大概率是
  模拟器多显示器/窗口状态问题，不是 App bug（App 进程稳定、无 FATAL 日志）

### 8.3 功能桩（离线不可实现，接口已留）

- `PaymentGateway`（hold/release/donate）= 本地桩，未接支付宝/微信
- `TimeProvider`（NTP）= 用系统时间，未接真实时间源
- `ContractNotifier` = 仅 App 通知，短信通道未接
- 验证码为**本地确定性生成**（`EvidenceUtils.dailyCode`），未接服务端下发
- 证据的参照物/图像一致性靠用户勾选，**未做图像比对**

### 8.4 其它

- GitHub Release **未发布**（网络不通）；`git remote` 里 `origin` 已配置
- 跨天时「今日」页标签不自动刷新（App 长期停留前台跨过零点的情况）
- 历史遗留：`applicationId` 与 `namespace` 不一致（见第 9 节），是为升级路径保留的，别乱改

---

## 9. 踩过的坑（务必读，能省很多时间）

1. **applicationId ≠ namespace**
   `applicationId = com.reverigma.habittrack`，`namespace = com.reverigma.mementideplus`。
   因此**不能**用 `"${context.packageName}.fileprovider"` 拼 FileProvider authority
   （manifest 里是 `com.reverigma.mementideplus.fileprovider`）——v0.5.51 刚修掉这个必崩 bug。
   统一用 `AppShare.AUTHORITY`。

2. **M3 组件的"隐藏"默认色**
   - `CardDefaults.cardColors()` 默认底色会落到 `SurfaceVariant`（比背景暗一大截）
   - `Card` 的 `elevation` 会按高度叠一层 `surfaceTint`(=primary) 色调，把 `surface` 压暗
   - `NavigationBarItem` 默认选中指示器是 `secondaryContainer`（本主题=鼠尾草绿）
   要精确控制就显式指定颜色 / 用 `Surface(tonalElevation = 0)`。

3. **`ksp { arg(...) }` 必须放 `app/build.gradle` 顶层**
   放进 `dependencies {}` 会报 `Cannot convert the provided notation to an object of type Dependency`。

4. **Gitee API**
   - 建 Release **必须带 `target_commitish`**，否则 `target_commitish is missing`
   - 传附件：`access_token` 必须放 **query**，文件用 `-F "file=@..."`；
     混用 `--data-urlencode` 与 `-F` 会失败（请求体类型冲突）
   - 中文 body 用 `--data-urlencode "body@文件路径"`（`@` 读文件）

5. **adb shell 里传 SQL 会被吞引号**
   用文件：`printf 'SQL' > /tmp/x.sql` → `adb push` → `run-as <pkg> sqlite3 db < /data/local/tmp/x.sql`
   （`run-as` 需要 **debuggable** 包，release 包不行 → 要验证 DB 就装 `assembleDebug`）

6. **release 包不能 `run-as`**；且 debug/release 签名不同，互相覆盖安装要先卸载。

7. **安装完必须重开 App**（安装会杀进程），否则看到的还是旧画面——上一任 agent 因此
   被用户质疑过两次"是不是没装"。

8. **MuMu 的 adb 端口** `16384/5555/7555` 是同一台设备，别当成三台。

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
$ADB -s 127.0.0.1:16384 shell am start -n com.reverigma.habittrack/com.reverigma.mementideplus.MainActivity
$ADB -s 127.0.0.1:16384 exec-out screencap -p > /tmp/shot.png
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
2. 装到模拟器并用**鼠标在 MuMu 窗口内**点一遍：设置页（确认「分享软件」正常、无「界面风格」）、
   发起一次契约流程（目标→押金→公益机构→协议→7 天冷静期）
3. 顺手把第 8.2 的模拟器输入问题定位掉，之后的自动化验证会顺很多
4. 再决定做哪块：真实支付/后端接入、证据图像比对、GitHub 同步发布、或继续打磨 UI
