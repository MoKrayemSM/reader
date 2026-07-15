// Top-level build file. Plugin versions are declared here (apply false) and
// applied in module build files. Keep versions in one place until we outgrow it
// and move to a gradle/libs.versions.toml catalog (recorded trigger).
plugins {
    id("com.android.application") version "8.6.1" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
    id("com.google.devtools.ksp") version "2.0.21-1.0.28" apply false
}
