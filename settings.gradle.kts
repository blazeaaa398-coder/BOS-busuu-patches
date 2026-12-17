rootProject.name = "BOS-busuu-patches"

pluginManagement {
    repositories {
        mavenLocal()
        gradlePluginPortal()
        google()
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/MorpheApp/registry")
            credentials {
                val envUser = System.getenv("GITHUB_ACTOR")
                val envToken = System.getenv("GITHUB_TOKEN")
                username = if (!envUser.isNullOrEmpty()) envUser else providers.gradleProperty("gpr.user").getOrElse("")
                password = if (!envToken.isNullOrEmpty()) envToken else providers.gradleProperty("gpr.key").getOrElse("")
            }
        }
        // Obtain baksmali/smali from source builds - https://github.com/iBotPeaches/smali
        // Remove when official smali releases come out again.
        maven { url = uri("https://jitpack.io") }
    }
}

plugins {
    id("app.morphe.patches") version "2.0.0"
}


include(":patches:stub")
