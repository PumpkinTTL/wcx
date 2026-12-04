# FORK 说明（本仓库维护约定）

本仓库是 [Johnny520/wcx](https://github.com/Johnny520/wcx) 的 fork。
目标：**跟进上游新功能** + **保留自己的改动** + **自己出包**。

---

## 分支模型

本地**只有一个工作分支 `master`**。上游的两个分支通过 remote 引用直接访问，不需要建本地分支。

```
本地 master            ← 唯一工作分支。上游代码 + 我们的改动，都在这
                       ↑ 跟踪 origin/master

upstream/master        ← 上游正式版快照（发版才有，稳）
upstream/dev           ← 上游活跃开发分支（有新功能，可能带 bug）

origin/master          ← 我们推上去的 master，推了自动构建出包
```

远程：

```
origin   → https://github.com/PumpkinTTL/wcx.git   (本 fork)
upstream → https://github.com/Johnny520/wcx.git    (原作者)
```

> `upstream/master` 和 `upstream/dev` 是 **remote-tracking ref**，`git fetch` 之后就能直接
> `git log upstream/dev`、`git diff master upstream/dev`，不用建本地分支。
> 只有当你需要「长期对照某个版本」时才值得建本地分支，一般不需要。

---

## 日常流程

### 1. 拉上游更新（最常用）

默认跟上游正式版（`upstream/master`，稳）：

```bash
scripts\sync-upstream.bat
```

想提前拿新功能（`upstream/dev`，可能带 bug）：

```bash
scripts\sync-upstream.bat --dev
```

脚本会自动：检查在 master 分支 → 检查工作区干净 → `git fetch upstream --tags` →
告诉你上游领先多少 → 合并 → 有冲突就停下等你处理。

解决冲突后：

```bash
git add .
git commit
git push origin master      # 推了自动构建
```

### 2. 自己改东西

直接改、提交到 `master`、推送。建议提交信息带 `fork:` 前缀，方便以后区分：

```bash
git commit -m "fork: 改默认主题为深色"
```

同步上游时如果冲突，一眼能看出哪是我们的改动。

### 3. 自己想先发版（非必要不做）

上游 `dev` 有新功能但还没发正式版，你想先出包：

```bash
git checkout master
scripts\sync-upstream.bat --dev    # 拉 upstream/dev
# 需要的话改 versionCode / versionName
git commit -am "fork: 基于 upstream/dev 自建版本"
git push origin master             # 自动构建出包
```

> 拉 dev 意味着接受上游还没发布的不稳定代码。非必要不要拉，等上游发版后
> `scripts\sync-upstream.bat` 即可。

### 4. 想看上游最近加了什么

```bash
git fetch upstream
git log --oneline upstream/dev -30                  # 上游最近 30 个提交
git log --oneline master..upstream/dev              # 我们还没跟上的
git diff master upstream/dev --stat                 # 差异概览
git log --oneline master..upstream/master           # 正式版比我们多的
```

---

## 构建（GitHub Actions）

### 两个 workflow

| 文件 | 状态 | 说明 |
|---|---|---|
| `.github/workflows/ci.yml` | **已禁用** | 上游原版，**不要改也不要启用**。它推 `master` 会自动打 tag 发正式 Release，推 `dev` 会自动发 `dev-test` Release，都会污染本 fork |
| `.github/workflows/fork-build.yml` | **启用** | 我们自己的：只构建 + 上传 artifact，**绝不创建 Release / tag** |

查看/切换状态：

```bash
gh workflow list --all -R PumpkinTTL/wcx
gh workflow disable "CI" -R PumpkinTTL/wcx     # 禁用（已完成）
gh workflow enable  "CI" -R PumpkinTTL/wcx     # 万一误启用，用这个再关
```

> ⚠️ 禁用状态存在 GitHub 侧。如果哪天误点了 Enable，`ci.yml` 会复活并自动发 Release。
> 需要双保险的话，可以把 `ci.yml` 里的 `push.branches` 删掉只留 `workflow_dispatch`。

### 触发方式

- **自动**：推送到 `master`
- **手动**：Actions → Fork Build → Run workflow（可指定分支/标签）

构建约 **35~50 分钟**（Rust native + R8 全量，上游自己也这个速度，偶发 70+ 分钟）。
超时上限 150 分钟。同一分支重复触发会取消上一个（`concurrency`）。

产物在 Actions 页面对应 run 的 **Artifacts**：

- `wcx-fork-apk-<sha>` — 4 个 APK（standard/legacy × arm64-v8a/armeabi-v7a）
- `wcx-fork-mapping-<sha>` — R8 混淆映射（排查崩溃用）

保留 30 天。

### 签名

签名优先级见 `app/build.gradle.kts` 注释：环境变量 → gradle 属性 → 本地默认 keystore → 不签名。

**fork-build.yml 的处理**：

| 情况 | 行为 |
|---|---|
| 配了 `KEYSTORE_BASE64` 等 4 个 secret | 用**你的固定签名**，包之间能互相覆盖升级 |
| 没配 | 自动生成**一次性 keystore**，只为能出测试包。⚠️ 每次构建签名都变，装之前必须先卸载 |

**配固定签名**（推荐，只需一次）：

```bash
# 1. 生成 keystore（用 JDK 21 的 keytool，PKCS12 格式）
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
gh secret set STORE_PASSWORD -R PumpkinTTL/wcx
gh secret set KEY_ALIAS      -R PumpkinTTL/wcx    # 填 wcx
gh secret set KEY_PASSWORD   -R PumpkinTTL/wcx

# 4. keystore 本体不要提交进仓库
```

> ⚠️ 自建签名和官方版**不同**，无法覆盖安装官方 APK，第一次装要先卸载官方版。
> 之后所有用同一 keystore 构建的包都能互相覆盖升级。

---

## 本地构建（可选）

上游 `settings.gradle.kts` 写死了 `maven { url = uri("file:///root/maven-mirror") }`（作者
Linux 环境的路径），并且删掉了 `google()` 仓库。本地构建需要：

1. **JDK 21**（本机当前是 JDK 1.8，不够）
2. **Rust** + Android targets：`rustup default stable` / `rustup target add ...`
3. **Android SDK** + `local.properties` 指向 SDK
4. **NDK 30.0.14904198**

`/root/maven-mirror` 在 Windows 上不存在，Gradle 会静默跳过；腾讯镜像 + mavenCentral 能覆盖
大部分依赖。若报缺 `androidx.*` / `com.android.*`，把 `google()` 加回去：

```kotlin
google {
    content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
    }
}
```

原版配置备份在 `settings.gradle.kts.bak`（含 `google()` 和 miuix 的 GitHub Packages 源，
后者需要 `GITHUB_TOKEN`）。

> 建议：**优先用 GitHub Actions**，本地环境坑多。上游自己的 CI 也是这条路。

---

## 已知问题（上游遗留，不是我们改坏的）

1. **`.gitmodules` 与实际不符**
   `.gitmodules` 声明 `libs/common/bsh`、`libs/common/reflekt` 是 submodule，但实际是
   **普通文件**提交进去的（`git ls-files -s | grep 160000` 为空）。`git clone --recursive`
   的 recursive 是空转。

2. **bsh 有两份**
   - `app/src/main/java/bsh/`（147 个 .java，被 app 直接编译，**实际生效**）
   - `libs/common/bsh/src/main/java/bsh/`（151 个 .java，没在 settings 的 include 里、
     也没被 app 依赖 = **死代码**，2.4M）
   两份内容有差异（如 `class BSHBlock` vs `public class BSHBlock`）。清理时小心，删错编译不过。

3. **仓库里提交了垃圾**
   `1785382211258.png`(2.2M)、`plugin-market-server.zip`、`settings.gradle.kts.bak`、
   `gradle-wrapper.properties.bak`、整个 `.idea/`、`deobf/unidbg-harness/natives/linux_64/*.so`(20M+)。

4. **无单元测试**
   上游 `AGENTS.md` 明说 "No unit tests — manual testing on real WeChat only"，300+ 功能全靠真机点。

5. **README 还是上游的**
   clone 地址、CI 徽章、Issues 链接全指向 `Johnny520/wcx`。

---

## 出包前检查清单

- [ ] `git log --oneline -1` 确认 commit 是想要的
- [ ] `app/build.gradle.kts` 里 `versionCode` / `versionName` 已递增
      （否则模块内置更新器不认，也装不上覆盖）
- [ ] 目标微信版本在 `HostInfo` 支持范围内（当前 8.0.69 ~ 8.0.79）
- [ ] Actions 里 Fork Build 绿灯
- [ ] 下载 artifact，真机装一遍（LSPosed 作用域要对）
