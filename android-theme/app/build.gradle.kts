plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// The 106 Aura wallpapers live once, in the repo's shared /assets folder.
// They are copied into the APK at build time instead of being duplicated in git.
val sharedWallpapers = rootProject.layout.projectDirectory.dir("../assets/wallpapers")
val generatedAssets = layout.buildDirectory.dir("generated/auraAssets")

val copyAuraWallpapers by tasks.registering(Copy::class) {
    from(sharedWallpapers) {
        include("full/*.jpg", "thumb/*.jpg")
        into("wallpapers")
    }
    into(generatedAssets)
}

android {
    namespace = "com.darjeelingwebstudio.aura.themes"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.darjeelingwebstudio.aura.themes"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    // Release builds use a real keystore when CI provides one; otherwise the
    // debug key, which is fine for sideloading onto your own phone.
    val ks = System.getenv("AURA_KEYSTORE_FILE")
    signingConfigs {
        if (ks != null && file(ks).length() > 0 && !System.getenv("AURA_KEY_ALIAS").isNullOrBlank()) {
            create("aura") {
                storeFile = file(ks)
                storePassword = System.getenv("AURA_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("AURA_KEY_ALIAS")
                keyPassword = System.getenv("AURA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = false // icon-pack drawables are looked up by name from other apps
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("aura") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    androidResources { noCompress += listOf("jpg") }
    sourceSets["main"].assets.srcDir(generatedAssets)
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

tasks.named("preBuild") { dependsOn(copyAuraWallpapers) }

dependencies {
    val bom = platform("androidx.compose:compose-bom:2025.12.01")
    implementation(bom)
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-compose:1.12.2")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250517")
}
