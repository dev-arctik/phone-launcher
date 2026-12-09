// build.gradle.kts
// Root build file: declares plugin versions once (from the version catalog) so modules can apply them.

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
