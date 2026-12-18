# 微净清理（WeClean）

一款原生 Android 的微信文件清理应用：只扫描微信专属存储目录，按类型统计占用空间，按内容精确识别重复文件并一键清理，按可配置时间阈值找出过期文件供选择性删除。全程本地处理、不联网、**未声明 INTERNET 权限**。

- 包名：`com.weclean.wechatcleaner`
- 版本：1.0.0（versionCode 1）
- 系统要求：Android 8.0+（minSdk 26），targetSdk 35

## 安装包

| 文件 | 大小 | 说明 |
| --- | --- | --- |
| `dist/WeClean-1.0.0-release.apk` | 1.3 MB | Release 构建（R8 压缩与资源裁剪），使用调试证书签名（v2 签名方案），适合直接侧载体验 |
| `dist/WeClean-1.0.0-debug.apk` | 9.4 MB | Debug 构建，未压缩，便于调试 |

SHA-256：

- release：`29a023a42cb05e79dfb2c25b9c59f91a3a75c20b5dabda8d04bd726a0046b39a`
- debug：`5ee7957c50f498cf4b26f123284adbfa32e583b7a12c91cc6375ab4343f1dec9`

安装方式：

```bash
adb install -r dist/WeClean-1.0.0-release.apk
```

> 面向开发与维护人员的完整设计说明见 [`docs/开发文档.md`](docs/开发文档.md)。

或把 APK 传到手机后点击安装（需允许「安装未知来源应用」）。Release 包为个人侧载用途使用调试签名，如需上架应用商店请替换为正式签名。

## 权限与首次启动

应用只申请与扫描/删除直接相关的存储权限，不申请网络、通讯录、位置等权限。

- **Android 11 及以上（API 30+）**：首次进入会展示权限说明页，点击按钮跳转到系统的「所有文件访问权限」设置页为微净开启开关；返回应用后自动开始首次扫描。
- **Android 8–10（API 26–29）**：使用 `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE` 运行时权限（`maxSdkVersion=29`）。
- 若在系统设置中撤销权限，回到应用时会立即清空扫描结果并回到权限引导页，不会保留可被误操作的旧数据。

## 功能说明

### 1. 仅限微信目录的扫描范围

扫描根目录硬编码白名单（`WechatRoots`），不会遍历其他目录：

| 目录 | 说明 |
| --- | --- |
| `tencent/MicroMsg` | 微信聊天文件（含 `Download`、`WeiXin` 等子目录） |
| `Pictures/WeiXin` | 微信保存的图片 |
| `DCIM/WeiXin` | 微信保存的视频/图片 |
| `Download/WeiXin` | 微信旧版下载目录 |
| `Android/data/com.tencent.mm` | 微信应用外部目录；**Android 11+ 系统禁止第三方应用枚举，界面显示「系统限制」并跳过**，Android 10 及以下可正常扫描 |

路径安全：`WechatPathGuard` 对每个候选路径做规范化与前缀校验（拒绝 `..` 穿越、相对路径、NUL、前缀伪造如 `MicroMsg2`、跨盘符）；目录遍历不跟随符号链接，并对根目录二次 canonical 校验；删除与哈希前再次拒绝符号链接并复核是否仍在允许的根目录内。

### 2. 分类统计

按扩展名归为 7 类：图片、视频、语音、文档、压缩包、安装包、其他。首页顶部展示环形总占用与各类别占比堆叠条，点击任一分类可查看该类文件明细并直接加入白名单。

### 3. 精确重复文件识别

- 先按文件大小分组，仅对同大小候选计算 SHA-256，避免无谓读取；
- 以 `(size, sha256)` 作为分组键，**内容完全一致**才判定为重复；
- 每组默认推荐保留修改时间最早的一份（时间相同按路径排序），其余标记为可清理；
- 若一组中其他副本已被保护，仍会保留至少一份未受保护副本，**任何重复组都不会被整体删除**。

重复页支持「一键清理 N 个副本 · 释放 X」、全选推荐/清空，以及对单个副本切换勾选或「设为保留」。

### 4. 过期文件清理

- 时间阈值支持 7 / 30 / 90 / 180 / 365 天（保存在 SharedPreferences，默认 30 天）；
- 过期文件列表可逐条勾选、全选/取消全选，或星标加入白名单；
- 「清理所选」只删除用户明确勾选的文件。

### 5. 清理前预览与二次确认

- 点击清理先弹出底部预览：汇总可释放空间（重复副本与过期文件取并集去重，避免重复计算）、按分类的空间构成、文件示例清单；
- 继续后弹出「再次确认删除？」对话框，明确文件数量与释放空间，确认后才开始删除；
- 删除过程显示不可取消的进度浮层（当前文件名 + 进度条），完成后弹出结果对话框（成功删除 / 安全跳过 / 删除失败及原因），并自动重新扫描刷新统计。

### 6. 三重误删保护（`ProtectionPolicy`）

优先级：**白名单 > 核心数据库扩展名（不可关闭）> 排除规则**。

- **白名单**：任何文件都可加入/移出白名单，加入后不会出现在重复清理或过期清理候选中；
- **核心数据库扩展名强制保护**：`db`、`sqlite`、`sqlite3`、`db-wal`、`db-shm`、`db-journal`，用于避免误删聊天记录数据库，不可被规则关闭；
- **排除规则**：支持按关键字、扩展名、文件夹名三类规则（不区分大小写），默认内置「聊天记录」「chatlog」「重要」「Backup」等规则；支持添加/删除/恢复默认，规则经 `RuleValidator` 校验（去重、最多 50 条、扩展名 1–10 位字母数字）。

清理执行时（`CleaningEngine`）在删除每个文件前会再次复核：保护策略、canonical 路径是否仍在允许根目录内、是否为符号链接、文件是否存在；任何一项不通过都会记为「安全跳过」而非删除。

## 项目结构

```
wechat-cleaner/
├── dist/                         # 已构建 APK 产物
├── gradle/ gradlew gradlew.bat   # Gradle Wrapper（8.9）
├── settings.gradle.kts           # 仓库与镜像配置、模块声明
├── build.gradle.kts
└── app/
    ├── build.gradle.kts          # AGP 8.7.3 / Kotlin 2.0.21 / Compose BOM 2024.12.01
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   └── java/com/weclean/wechatcleaner/
        │       ├── MainActivity.kt / WeCleanApp.kt / MainViewModel.kt
        │       ├── core/       # 分类、根目录、路径防护、保护策略、规则校验、扫描与去重、清理、派生计算、权限判定
        │       ├── data/       # PreferencesStore（白名单/规则/过期阈值）
        │       ├── model/      # 领域模型与 UiState
        │       └── ui/         # Compose 界面（首页、概览、重复、过期、规则页、清理浮层、主题组件）
        └── test/
            └── java/com/weclean/wechatcleaner/
                ├── MainViewModelFlowTest.kt   # Robolectric 端到端流程测试
                └── core/*Test.kt              # 8 个核心逻辑单元测试类
```

## 构建与验证

环境要求：JDK 17、Android SDK（platform `android-35`、build-tools `35.0.0`）。本机验证时工具链位于 `D:\wb-android-toolchain`（Corretto JDK 17、Gradle 8.9、Android SDK），`local.properties` 中 `sdk.dir` 指向该 SDK，可按本机环境修改。

```bash
# 单元测试 + 端到端测试 + Lint + 构建 Debug/Release
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease
```

> 说明：Gradle Wrapper 首次运行需要从 `services.gradle.org` 下载发行包；网络受限时可直接使用本机安装的 Gradle 8.9。项目路径含中文时已通过 `gradle.properties` 中的 `android.overridePathCheck=true` 允许构建；但部分环境下 JVM 测试工作进程在中文路径下可能出现类加载异常，可将源码同步到纯 ASCII 路径（如 `D:\wb-wechat-build`）后执行相同的 Gradle 任务。`settings.gradle.kts` 已配置阿里云/腾讯云 Maven 镜像作为兜底。

验证结果（本次交付构建）：

- 单元测试与端到端测试共 **40 项全部通过**：`FileClassifierTest`(2)、`WechatPathGuardTest`(6)、`ProtectionPolicyTest`(6)、`RuleValidatorTest`(4)、`WechatRootsTest`(2)、`WechatScanEngineTest`(6)、`DerivedCalculatorTest`(9)、`CleaningEngineTest`(4)，以及 `MainViewModelFlowTest`(1) —— 在 Robolectric SDK 34 下完整走通「授予权限 → 扫描 → 重复推荐 → 白名单 → 重复清理预览/二次确认/删除 → 自动重扫 → 过期清理 → 规则校验」。
- `lintDebug`：**No issues found**（0 error / 0 warning）。
- APK 校验：`apksigner verify` 通过（v2 签名）；`aapt2 dump badging` 确认包名 `com.weclean.wechatcleaner`、minSdk 26、targetSdk 35，仅声明 READ/WRITE_EXTERNAL_STORAGE（maxSdk 29）与 MANAGE_EXTERNAL_STORAGE，无 INTERNET 权限。

## 已知限制

1. **不访问微信内部私有数据目录**：非 root 设备无法读取 `/data/data/com.tencent.mm` 下的聊天记录数据库与内部缓存，应用也不尝试访问；扫描范围仅限上表 5 个外部存储目录。任何位于扫描目录中的 `.db` 系列文件（如备份的数据库）均被强制保护。
2. **Android 11+ 无法枚举 `Android/data/com.tencent.mm`**：受系统分区存储限制，即使拥有「所有文件访问权限」也不能列出该目录，界面会明确提示「系统限制」并跳过，不影响其他目录。
3. **删除不可恢复**：文件为直接删除，不进入回收站或应用内备份；清理前请确认预览中的可释放空间与文件清单。
4. **去重需要读取内容**：对同大小文件逐一计算 SHA-256，超大视频文件较多时哈希阶段耗时会更长（界面有确定进度与取消按钮）。
5. **Release 签名**：当前 Release APK 使用调试证书签名，仅适合个人侧载与测试，不适用于正式发布。
