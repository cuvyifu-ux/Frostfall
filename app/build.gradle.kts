import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.frostfall.snow"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "com.frostfall.snow"
        minSdk = 26
        targetSdk = 36
        versionCode = 141
        versionName = "2.8.0"
        resourceConfigurations += listOf("zh", "en")

        // 编译时间与更新源：时间按发布日固定，不随每次构建变动。
        buildConfigField("String", "BUILD_TIME", "\"2027-01-02\"")
        buildConfigField(
            "String",
            "UPDATE_URL",
            "\"" + ((project.findProperty("updateUrl") as String?)
                ?: "https://github.com/cuvyifu-ux/Frostfall/releases/latest") + "\"",
        )
    }

    flavorDimensions += "edition"
    productFlavors {
        create("full") {
            dimension = "edition"
            buildConfigField("boolean", "PREVIEW", "false")
        }
        // 功能预览包：UI 全保留，只写配置、不注入 Hook，也没有 Xposed 入口。
        create("preview") {
            dimension = "edition"
            applicationIdSuffix = ".preview"
            versionNameSuffix = "-preview"
            buildConfigField("boolean", "PREVIEW", "true")
        }
    }

    /*
     * 签名材料不进仓库：local.properties 里配 frostfall.storeFile / storePassword /
     * keyAlias / keyPassword。没有配置时 release 退回 debug 签名，保证任何人克隆后
     * 都能直接 assembleRelease。
     */
    val localProps = Properties().apply {
        val file = rootProject.file("local.properties")
        if (file.exists()) file.inputStream().use { load(it) }
    }
    val releaseKeyPath = localProps.getProperty("frostfall.storeFile")
    val hasReleaseKey = releaseKeyPath != null && file(releaseKeyPath).exists()

    signingConfigs {
        if (hasReleaseKey) {
            create("frostfall") {
                storeFile = file(releaseKeyPath!!)
                storePassword = localProps.getProperty("frostfall.storePassword")
                keyAlias = localProps.getProperty("frostfall.keyAlias")
                keyPassword = localProps.getProperty("frostfall.keyPassword")
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            // Xposed 入口靠反射加载，R8 收不得，关掉压缩保证 Hook 不被剥。
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = if (hasReleaseKey) {
                signingConfigs.getByName("frostfall")
            } else {
                signingConfigs.getByName("debug")
            }
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/*.kotlin_module"
        }
    }

    lint {
        abortOnError = false
    }
}

kotlin {
    jvmToolchain(21)
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // 经典 Xposed API，仅编译期使用；运行期由 LSPosed 提供
    compileOnly("de.robv.android.xposed:api:82")

    implementation("top.yukonga.miuix.kmp:miuix-ui-android:0.9.5-rc08")
    implementation("top.yukonga.miuix.kmp:miuix-icons-symbol-android:0.9.5-rc08")
    implementation("top.yukonga.miuix.kmp:miuix-blur-android:0.9.5-rc08")

    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.compose.animation:animation:1.13.1")
    implementation("androidx.compose.foundation:foundation:1.13.1")
    implementation("androidx.compose.ui:ui:1.13.1")
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
}
