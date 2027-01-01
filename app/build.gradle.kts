import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Clé de publication, gardée hors du dépôt : -PthorKey=/chemin/keystore.properties
val key = (findProperty("thorKey") as String?)?.let { path ->
    Properties().apply { file(path).inputStream().use(::load) } to file(path).parentFile
}

android {
    namespace = "io.github.thorleds"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.thorleds"
        minSdk = 33 // le Thor est livré avec Android 13
        targetSdk = 35
        versionCode = 18
        versionName = "3.6"
    }
    signingConfigs {
        if (key != null) create("release") {
            val (values, folder) = key
            storeFile = folder.resolve(values.getProperty("storeFile"))
            storePassword = values.getProperty("storePassword")
            keyAlias = values.getProperty("keyAlias")
            keyPassword = values.getProperty("keyPassword")
        }
    }
    buildTypes { release { signingConfig = signingConfigs.findByName("release") } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    // libthorleds.so est un exécutable : Android doit l'extraire de l'APK pour qu'on puisse le lancer.
    packaging { jniLibs { useLegacyPackaging = true } }
}

kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.11.0")
    testImplementation("junit:junit:4.13.2")
}
