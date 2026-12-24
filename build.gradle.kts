// Root build.gradle.kts for CloudStream plugin

buildscript {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
    dependencies {
        classpath("com.android.tools.build:gradle:7.0.4")
        classpath("com.github.recloudstream:gradle:-SNAPSHOT")
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:1.9.22")
    }
}

allprojects {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}

// Apply CloudStream plugin to root project
apply(plugin = "com.lagradost.cloudstream3.gradle")

// Configure CloudStream extension at root level
extensions.getByName<com.lagradost.cloudstream3.gradle.CloudstreamExtension>("cloudstream").setRepo("HachiTheStampede/cs-hachi")

subprojects {
    apply(plugin = "com.android.library")
    apply(plugin = "kotlin-android")
}

task<Delete>("clean") {
    delete(rootProject.buildDir)
}