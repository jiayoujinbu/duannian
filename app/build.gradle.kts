import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// 想把编译结果放到别处，就在 local.properties 里写 build.dir=路径；不写就用默认位置
val localFile = rootProject.file("local.properties")
if (localFile.exists()) {
    val local = Properties().apply { localFile.inputStream().use { load(it) } }
    local.getProperty("build.dir")?.let { layout.buildDirectory = file(it) }
}

// 签名密码放在 keystore/signing.properties（不进 git）
val signingFile = rootProject.file("keystore/signing.properties")
val signingProps = Properties().apply {
    if (signingFile.exists()) signingFile.inputStream().use { load(it) }
}

android {
    namespace = "com.duannian.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.duannian.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 5
        versionName = "1.0.4"
    }

    signingConfigs {
        if (signingFile.exists()) create("release") {
            storeFile = rootProject.file("keystore/duannian-release.jks")
            storePassword = signingProps.getProperty("storePassword")
            keyAlias = "duannian"
            keyPassword = signingProps.getProperty("keyPassword")
        }
    }

    buildTypes {
        // 「断念测试」：和正式版分开装，记录也分开，用来先在手机上试
        debug {
            applicationIdSuffix = ".test"
            versionNameSuffix = "-测试"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}

// 测试会读这个文件；不写明的话，只改文字时测试不会重新运行
tasks.withType<Test>().configureEach { inputs.file("src/main/assets/duannian.json") }

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.3")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20231013")
}
