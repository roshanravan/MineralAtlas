plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.roshanravan.mineralatlas"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.roshanravan.mineralatlas"
        minSdk = 26
        targetSdk = 36
        versionCode = 44
        versionName = "1.0.0-rc3"
        val channel = providers.gradleProperty("editionChannel").orNull?.trim().orEmpty()
            .ifBlank { if (providers.gradleProperty("privateAssets").isPresent) "private" else "standard" }
        buildConfigField("String", "EDITION_CHANNEL", "\"$channel\"")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    val privateAssets = providers.gradleProperty("privateAssets")
    if (privateAssets.isPresent) {
        require(providers.gradleProperty("editionChannel").orNull != "community-beta") {
            "Community Beta Edition must NEVER bundle privateAssets."
        }
        val assetsPath = rootProject.file(privateAssets.get()).canonicalFile
        val localPath = rootProject.file(".local").canonicalFile
        require(assetsPath.toPath().startsWith(localPath.toPath()) && assetsPath.isDirectory) {
            "Private assets must be prepared in an existing directory under .local."
        }
        sourceSets.getByName("debug").assets.srcDir(assetsPath)
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.material3)
    implementation(libs.icons)
    implementation(libs.activity)
    implementation(libs.navigation)
    testImplementation(libs.junit)
}
