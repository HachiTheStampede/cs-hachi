plugins {
    kotlin("jvm") version "1.8.0"
}

repositories {
    mavenCentral()
    maven { url = uri("https://jitpack.io") }
}

dependencies {
    implementation("com.github.recloudstream:cloudstream-api:v4.7.0-129-g6c53b8a")
}

kotlin {
    jvmToolchain(17)
}

tasks.register("buildPlugin", Jar::class) {
    archiveFileName.set("TurkAnimeProvider.jar")
    from(sourceSets.main.get().output)
}

build.dependsOn(tasks.named("buildPlugin"))
