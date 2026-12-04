# FORK 说明（本仓库维护约定）

本仓库是 [Johnny520/wcx](https://github.com/Johnny520/wcx) 的 fork。
上游持续更新，我们要**跟进上游功能**，同时**保留自己的改动**并**自己出包**。

---

## 分支约定

| 分支 | 作用 | 跟踪 | 能不能直接改 |
|---|---|---|---|
| `dev` | **主力开发分支**。上游功能 + 我们自己的修改都在这里 | `origin/dev` | ✅ 可以，自己的改动都提交到这 |
| `master` | 上游发版镜像，只用来对照/取正式版本 | `upstream/master` | ❌ 不要改，只做快进 |
| `upstream-dev` | 上游活跃分支的只读镜像，方便 diff / cherry-pick | `upstream/dev` | ❌ 只读 |

> 上游的活跃开发分支是 **`dev`**，`master` 只是发版快照。
> 所以跟功能要跟 `upstream/dev`，不是 `upstream/master`。

远程：

```
origin   → https://github.com/PumpkinTTL/wcx.git   (本 fork)
upstream → https://github.com/Johnny520/wcx.git    (原作者)
```

---

## 日常流程

### 1. 跟进上游新功能（最常用）

```bash
git checkout dev
scripts\sync-upstream.bat          # merge 方式，保留我们的提交
# 或
scripts\sync-upstream.bat --rebase # 历史更线性，冲突时逐个解决
```

脚本会自动：
- 检查当前在 dev、工作区干净
- `git fetch upstream --tags`
- 告诉你上游领先多少提交
- 合并 `upstream/dev` 进来
- 有冲突就停下等你解决

解决冲突后：

```bash
git add .
git commit          # merge 方式
# 或 git rebase --continue   (rebase 方式)
git push origin dev
```

### 2. 自己改东西

直接改、直接提交到 `dev`、直接 `git push`。

建议提交信息带 `fork:` 前缀，方便以后区分哪些是自己的改动：

```bash
git commit -m "fork: 改默认主题为深色"
```

这样同步上游时如果冲突，一眼能看出是我们自己的修改。

### 3. 想同步上游正式版（master）

```bash
git fetch upstream
git checkout master
git merge --ff-only upstream/master   # 只做快进，不产生合并提交
git push origin master                # 需要时同步到 GitHub
git checkout dev
```

### 4. 想看上游最近加了什么功能

```bash
git fetch upstream
git log --oneline upstream/dev -30                    # 上游最近 30 个提交
git log --oneline dev..upstream/dev                   # 我们还没跟上的
git diff dev upstream/dev --stat                      # 差异概览
git log --oneline upstream/dev --no-merges | grep -i feat   # 只找新功能
```

---

## 构建（GitHub Actions）

### 两个 workflow 的分工

| 文件 | 状态 | 说明 |
|---|---|---|
| `.github/workflows/ci.yml` | **已禁用** | 上游原版，**不要改也不要启用**。它推 `dev` 会自动发 `dev-test` Release，推 `master` 会自动打 tag 发正式 Release，都会污染本 fork |
| `.github/workflows/fork-build.yml` | **启用** | 我们自己的构建：只构建 + 上传 artifact，**绝不创建 Release / tag** |

已禁用的原因和恢复方法：

```bash
gh workflow list -R PumpkinTTL/wcx
gh workflow disable "CI" -R PumpkinTTL/wcx     # 禁用（已完成）
gh workflow enable  "CI" -R PumpkinTTL/wcx     # 需要时恢复
```

### 怎么触发 fork-build

- **自动**：推送到 `dev` 分支
- **手动**：Actions → Fork Build → Run workflow（可以指定分支/标签）

构建约 **35~50 分钟**（Rust native + R8 全量）。超时上限 150 分钟。

产物在 Actions 页面对应 run 的 **Artifacts** 里：
- `wcx-fork-apk-<sha>` — 4 个 APK（standard/legacy × arm64-v8a/armeabi-v7a）
- `wcx-fork-mapping-<sha>` — R8 混淆映射（排查崩溃用）

保留 30 天。

### 签名

签名配置的优先级（见 `app/build.gradle.kts` 注释）：环境变量 → gradle 属性 → 本地默认 keystore → 不签名。

**fork-build.yml 的处理**：

| 情况 | 行为 |
|---|---|
| 配了 `KEYSTORE_BASE64` 等 4 个 secret | 用**你的固定签名**，包之间能互相覆盖升级 |
| 没配 | 自动生成**一次性 keystore**，只为能出测试包。⚠️ 每次构建签名都变，装之前必须先卸载旧包 |

**要固定签名**（推荐，只需配一次）：

```bash
# 1. 生成 keystore（JDK 21 的 keytool，PN12 格式）
keytool -genkeypair -v \
  -keystore wcx-fork.jks -storetype PKCS12 \
  -alias wcx -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=WCX Fork, O=Fork, C=CN"

# 2. base64 编码成一行
#    Linux/macOS:
base64 -w0 wcx-fork.jks > wcx-fork.jks.b64
#    Windows PowerShell:
#    [Convert]::ToBase64String([IO.File]::ReadAllBytes("wcx-fork.jks")) | Set-Content wcx-fork.jks.b64

# 3. 上传 4 个 secret
gh secret set KEYSTORE_BASE64 -R PumpkinTTL/wcx < wcx-fork.jks.b64
gh secret set STORE_PASSWORD -R PumpkinTTL/wcx   # 交互输入
gh secret set KEY_ALIAS      -R PumpkinTTL/wcx   # 填 wcx
gh secret set KEY_PASSWORD   -R PumpkinTTL/wcx

# 4. keystore 本体不要提交进仓库
```

> ⚠️ 自己生成的签名和官方版**不同**，无法覆盖安装官方 APK，第一次装要先卸载官方版。
> 之后所有用同一个 keystore 构建的包都能互相覆盖升级。

---

## 本地构建（可选，CI 之外）

上游 `settings.gradle.kts` 里写死了 `maven { url = uri("file:///root/maven-mirror") }`（作者本地/CI 的 Linux 路径），并且删掉了 `google()` 仓库。本地要构建需要：

1. **JDK 21**（本机当前是 JDK 1.8，不够）
2. **Rust**：`rustup default stable`（或 nightly），装 Android targets
3. **Android SDK** + `local.properties` 指向 SDK
4. **NDK 30.0.14904198**

`settings.gradle.kts` 里的 `/root/maven-mirror` 在 Windows 上不存在，但 Gradle 会静默跳过不存在的本地仓库，腾讯镜像 + mavenCentral 能覆盖大部分依赖。如果报缺 `androidx.*` / `com.android.*`，把 `google()` 加回去：

```kotlin
google {
    content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
    }
}
```

原版配置备份在 `settings.gradle.kts.bak`（上游提交的，里面有 `google()` 和 miuix 的 GitHub Packages 源；后者需要 `GITHUB_TOKEN`）。

> 建议：**优先用 GitHub Actions 构建**，本地环境坑多。上游自己的 CI 也是这条路。

---

## 已知问题（上游遗留，不是我们改坏的）

1. **`.gitmodules` 与实际不符**
   `.gitmodules` 声明 `libs/common/bsh`、`libs/common/reflekt` 是 submodule，但实际是**普通文件**提交进去的（`git ls-files -s | grep 160000` 为空）。所以 `git clone --recursive` 的 recursive 是空转。

2. **bsh 有两份**
   - `app/src/main/java/bsh/`（147 个 .java，被 app 直接编译，实际生效）
   - `libs/common/bsh/src/main/java/bsh/`（151 个 .java，**没在 settings 的 include 里、也没被 app 依赖 = 死代码**，2.4M）
   两份内容有差异（如 `class BSHBlock` vs `public class BSHBlock`）。清理时要小心，删错会编译不过。

3. **仓库里提交了垃圾**
   `1785382211258.png`(2.2M)、`plugin-market-server.zip`、`settings.gradle.kts.bak`、`gradle-wrapper.properties.bak`、整个 `.idea/`、`deobf/unidbg-harness/natives/linux_64/*.so`(20M+)。

4. **无单元测试**
   上游 `AGENTS.md` 明说 "No unit tests — manual testing on real WeChat only"，300+ 功能全靠真机点。

5. **README 还是上游的**
   clone 地址、CI 徽章、Issues 链接全指向 `Johnny520/wcx`。

---

## 出包前检查清单

- [ ] `git log --oneline -1` 确认 commit 是想要的
- [ ] `app/build.gradle.kts` 里 `versionCode` / `versionName` 已递增（否则模块内置更新器不认）
- [ ] 目标微信版本在 `HostInfo` 支持的范围内（当前 8.0.69 ~ 8.0.79）
- [ ] Actions 里 Fork Build 绿灯
- [ ] 下载 artifact，真机装一遍（尤其 LSPosed 作用域要对）
