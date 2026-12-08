import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.2.10"
    id("org.jetbrains.compose") version "1.9.3"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10"
}

group = "com.tideng.schedule"
version = "1.2.2"

kotlin {
    jvmToolchain(21)
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

sourceSets {
    named("main") {
        // 与 Android 共用同一份纯 Java 协议层
        java.srcDir("../shared/src/main/java")
    }
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    // Compose Desktop 的 Dispatchers.Main 由 Swing 调度器提供
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
    implementation("org.json:json:20240303")
}

compose.desktop {
    application {
        mainClass = "com.tideng.schedule.desktop.MainKt"

        nativeDistributions {
            // MSI 需要 WiX，先只配置 EXE；需要 MSI 时再加 TargetFormat.Msi
            targetFormats(TargetFormat.Exe)
            packageName = "TideSchedule"
            packageVersion = "1.2.2"
            description = "潮汐课表 Windows 桌面端"
            vendor = "TideSchedule"
            windows {
                menuGroup = "潮汐"
                shortcut = true
                // 关闭目录选择：老用户再次安装时直接原地升级，不再重选目录
                dirChooser = false
                perUserInstall = true
                // 不显式指定 upgradeUuid：jpackage 会按 vendor + packageName 推导出稳定的
                // UpgradeCode，老版本安装才能被识别为同一个应用并原地升级。不要改这两个值。
                iconFile.set(project.file("icons/app-icon.ico"))
            }
        }
    }
}
