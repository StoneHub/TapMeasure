// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    // Use aliases from the version catalog (libs.versions.toml)
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
}
