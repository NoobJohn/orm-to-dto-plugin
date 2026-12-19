plugins {
    id("java")
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = "com.devtool"
version = "1.1.0"

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        // 目标 IDE：PyCharm Community 2026.3（插件装到 Prof 版同样可用）
        pycharm("2026.3.1")
        bundledPlugin("PythonCore")
    }

    // 单元测试：仅测试纯 Java 的解析/生成/校验逻辑，不依赖 IDE 运行时
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

intellijPlatform {
    buildSearchableOptions = false

    pluginConfiguration {
        name = "ORM2DTO - Pydantic DTO Generator"
        version = "1.1.0"
        // description / change-notes 由 src/main/resources/META-INF/plugin.xml 提供。
        // 切勿在此重复设置：Gradle 配置会覆盖 plugin.xml 中的富文本。

        ideaVersion {
            sinceBuild = "263"
            untilBuild = "263.*"
        }
    }

    signing {
        certificateChain = providers.environmentVariable("CERTIFICATE_CHAIN")
        privateKey = providers.environmentVariable("PRIVATE_KEY")
        password = providers.environmentVariable("PRIVATE_KEY_PASSWORD")
    }

    publishing {
        token = providers.environmentVariable("PUBLISH_TOKEN")
    }

    pluginVerification {
        ides {
            recommended()
        }
    }
}

tasks {
    withType<JavaCompile> {
        options.encoding = "UTF-8"
    }

    test {
        useJUnitPlatform()
        testLogging {
            events("passed", "skipped", "failed")
            showStandardStreams = false
        }
    }
}
