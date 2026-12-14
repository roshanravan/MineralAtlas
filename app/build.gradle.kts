import java.util.Properties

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
        versionCode = 51
        versionName = "1.0.1"
        val channel = providers.gradleProperty("editionChannel").orNull?.trim().orEmpty()
            .ifBlank { if (providers.gradleProperty("privateAssets").isPresent) "full" else "standard" }
        buildConfigField("String", "EDITION_CHANNEL", "\"$channel\"")
    }

    // Opt-in owner-controlled production release signing loaded strictly from environment variables
    // or gitignored `.local/release-signing.properties` (literal key=value lines so special characters
    // like backslashes in passwords are never altered by java.util.Properties escaping).
    val signingPropsFile = rootProject.file(".local/release-signing-v51.properties").takeIf { it.isFile }
        ?: rootProject.file(".local/release-signing-v50.properties").takeIf { it.isFile }
        ?: rootProject.file(".local/release-signing-v49.properties").takeIf { it.isFile }
        ?: rootProject.file(".local/release-signing.properties")
    val signingProps = buildMap<String, String> {
        if (signingPropsFile.isFile) {
            signingPropsFile.readLines(Charsets.UTF_8).forEach { raw ->
                val line = raw.removePrefix("\uFEFF")
                val eq = line.indexOf('=')
                if (eq > 0 && !line.trimStart().startsWith("#")) {
                    put(line.substring(0, eq).trim(), line.substring(eq + 1))
                }
            }
        }
    }
    val releaseStorePath = System.getenv("MINERALATLAS_RELEASE_KEYSTORE")?.takeIf { it.isNotBlank() }
        ?: signingProps["storeFile"]?.takeIf { it.isNotBlank() }
    val releaseStorePass = System.getenv("MINERALATLAS_RELEASE_STORE_PASS")?.takeIf { it.isNotBlank() }
        ?: signingProps["storePassword"]?.takeIf { it.isNotBlank() }
    val releaseKeyAlias = System.getenv("MINERALATLAS_RELEASE_KEY_ALIAS")?.takeIf { it.isNotBlank() }
        ?: signingProps["keyAlias"]?.takeIf { it.isNotBlank() }
    val releaseKeyPass = System.getenv("MINERALATLAS_RELEASE_KEY_PASS")?.takeIf { it.isNotBlank() }
        ?: signingProps["keyPassword"]?.takeIf { it.isNotBlank() }

    val hasReleaseSigning = releaseStorePath != null &&
        file(releaseStorePath).isFile &&
        releaseStorePass != null &&
        releaseKeyAlias != null &&
        releaseKeyPass != null

    if (hasReleaseSigning) {
        signingConfigs {
            create("release") {
                storeFile = file(releaseStorePath!!)
                storePassword = releaseStorePass
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPass
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            isShrinkResources = false
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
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
        sourceSets.getByName("release").assets.srcDir(assetsPath)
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
