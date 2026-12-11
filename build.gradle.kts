plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
}

// Keep build intermediates on local NTFS disk to avoid Google Drive sync file locks
// and dramatically speed up incremental Gradle builds.
val localBuildRoot = File(System.getProperty("java.io.tmpdir"), "handoc-gradle-build")
allprojects {
    layout.buildDirectory.set(File(localBuildRoot, name))
}
