pluginManagement {
    buildscript {
        repositories {
            google()
            mavenCentral()
            maven { url = uri("https://storage.googleapis.com/r8-releases/raw") }
        }
        dependencies {
            // LiteRT-LM 0.20.0 ships Java 25 bytecode (class-file major 69).
            // Override the older AGP-bundled D8/R8 so the Android dex step can read it.
            classpath("com.android.tools:r8:9.5.25")
        }
    }
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "TEaG3sky"
include(":app")
