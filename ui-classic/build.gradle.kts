import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The classic (2.26) skin: its chrome, first-run choice and screens over 3.0's presentation layer. Android only —
// settings.gradle.kts includes this module only when plezy.android is on, so its Android target is always applied.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.android.lint)
}

kotlin {
    jvmToolchain(27)

    extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
        namespace = "com.edde746.plezy.classic"
        compileSdk = 37
        minSdk = 25
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    sourceSets {
        commonMain.dependencies {
            // 3.0's UI: its api surface already carries :shared, Compose and Navigation 3.
            implementation(project(":ui-compose"))
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.navigation3.ui)
            // The classic frame takes the system Back like 3.0's chrome (a Java/Kotlin Android library: commonMain of
            // this Android-only module is an Android compile).
            implementation(libs.androidx.activity.compose)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
