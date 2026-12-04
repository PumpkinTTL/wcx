// 本仓库（fork）专用的 Gradle init script，由 fork-build.yml 注入。
//
// 为什么需要它：
//   上游 settings.gradle.kts 把 google() 删了、加了 Linux 专属的 file:///root/maven-mirror，
//   pluginManagement 里只剩 gradlePluginPortal() 能解析第三方插件。
//   而 com.mikepenz.aboutlibraries.plugin 只发布在 Gradle Plugin Portal（mavenCentral 和
//   腾讯镜像都是 404），fork 首次构建 Gradle 缓存未命中时，一旦 portal 抖动就整包失败。
//
// 为什么不直接改 settings.gradle.kts：
//   那个文件上游在持续修改，直接改会让每次 merge upstream 都冲突。
//   用 init script 注入仓库，settings.gradle.kts 保持上游原样，merge 永远不冲突。
//
// 注入方式：fork-build.yml 里
//   ./gradlew -I .github/gradle/fork-repositories.init.gradle.kts assembleRelease

def extraPluginRepos = [
    'https://maven.aliyun.com/repository/gradle-plugin',
    'https://maven.aliyun.com/repository/public',
]

def extraDependencyRepos = [
    'https://maven.aliyun.com/repository/google',
    'https://maven.aliyun.com/repository/public',
]

// settingsEvaluated 在 settings.gradle.kts 执行完之后触发，此时可以追加仓库
settingsEvaluated { settings ->
    // 1) 插件解析仓库（pluginManagement）
    def pm = settings.pluginManagement
    if (pm != null) {
        extraPluginRepos.each { String url ->
            pm.repositories.maven { repo ->
                repo.name = "forkExtraPlugin-${url.replaceAll('[^A-Za-z0-9]', '_')}"
                repo.url = url
                repo.allowInsecureProtocol = false
            }
        }
        // 把 Gradle Plugin Portal 提到前面，保证官方插件优先命中
        def portal = pm.repositories.findByName('Gradle Central Plugin Repository')
        if (portal != null) {
            pm.repositories.remove(portal)
            pm.repositories.addFirst(portal)
        }
    }

    // 2) 依赖解析仓库（dependencyResolutionManagement）
    def drm = settings.dependencyResolutionManagement
    if (drm != null) {
        extraDependencyRepos.each { String url ->
            drm.repositories.maven { repo ->
                repo.name = "forkExtraDep-${url.replaceAll('[^A-Za-z0-9]', '_')}"
                repo.url = url
                repo.allowInsecureProtocol = false
            }
        }
    }
}

// 兜底：万一 settingsEvaluated 没覆盖到（老 Gradle 或插件行为差异），
// 在 project 级别再补一次。dependencyResolutionManagement 的
// FAIL_ON_PROJECT_REPOS 模式下 project 级 repositories 会被忽略，
// 所以这里只在 settings 级没生效时才有意义，不会造成冲突。
allprojects { project ->
    project.buildscript.repositories.maven { repo ->
        repo.name = 'forkExtraBuildscript'
        repo.url = 'https://maven.aliyun.com/repository/gradle-plugin'
    }
}
