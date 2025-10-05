plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "liuliangbin.com.car"
    compileSdk = 34

    defaultConfig {
        applicationId = "liuliangbin.com.car"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
    composeOptions {
        // 确保 Compose 编译器扩展版本与 Compose BOM 和项目 Kotlin 版本兼容。
        // compose-bom:2024.06.00 推荐使用 1.5.14 (通常与 Kotlin 1.9.24 兼容)。
        kotlinCompilerExtensionVersion = "1.5.14"
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    // Compose 依赖
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material.iconsExtended) // 添加 material-icons-extended 依赖
    debugImplementation(libs.androidx.ui.tooling)

    // Coil 依赖
    implementation(libs.coil.compose)

    // OkHttp 和 Gson 依赖
    implementation("com.squareup.okhttp3:okhttp:5.1.0")
    implementation("com.google.code.gson:gson:2.13.2")

    // PictureSelector 图片选择库
    implementation(libs.picture.selector)
    implementation(libs.picture.selector.compress)
    implementation(libs.picture.selector.ucrop)
}