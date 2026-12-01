import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// ---------------------------------------------------------------------------
// The half of the application that does not know what a phone is.
//
// Plugin versions are declared once in the root build.gradle.kts. This module
// only applies them, which keeps the Kotlin Gradle plugin in one build-wide
// classloader instead of loading it independently in every sibling project.
//
// Compose Multiplatform 1.8.2 rather than 1.9.x: the 1.9 line is built on
// Compose 1.9 and Material3 1.4, which want compileSdk 36, and compileSdk 36
// needs a newer Android Gradle plugin than the 8.6.1 this project is pinned to.
// 1.8.2 is the newest release that compiles against compileSdk 35.
// ---------------------------------------------------------------------------
plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.jetbrains.compose")
    id("com.google.devtools.ksp")
}

kotlin {
    jvmToolchain(17)

    androidTarget {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    jvm("desktop") {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    sourceSets {
        // Both targets are the JVM, so almost all of the code lives in one
        // source set between commonMain and the two platforms. It is wired by
        // hand rather than with applyDefaultHierarchyTemplate() because the
        // template has no name for "Android and the desktop but not iOS", and
        // an intermediate source set it does not know about is silently left
        // out of every compilation.
        val commonMain by getting
        val jvmShared by creating {
            dependsOn(commonMain)
            kotlin.srcDir(layout.buildDirectory.dir("generated/buildCommit"))
        }
        val androidMain by getting { dependsOn(jvmShared) }
        val desktopMain by getting {
            dependsOn(jvmShared)
        }

        val commonTest by getting
        val jvmSharedTest by creating {
            dependsOn(commonTest)
            dependencies { implementation(kotlin("test")) }
        }
        val androidUnitTest by getting { dependsOn(jvmSharedTest) }
        val desktopTest by getting { dependsOn(jvmSharedTest) }

        // api, not implementation: :app compiles against Compose, Room and the
        // coroutines types that appear in this module's public signatures, and
        // it no longer declares any of them itself. One version of Compose in
        // the build, chosen here.
        jvmShared.dependencies {
            api(compose.runtime)
            api(compose.foundation)
            api(compose.material3)
            api(compose.ui)

            // The shared-axis route change and the card's arrival animation
            // live in this module now, so the animation artifact is declared
            // here rather than being inherited from whatever :app happens to
            // pull in.
            api(compose.animation)

            // Room 2.8.5 includes the AndroidSQLiteDriver suspending-transaction
            // deadlock fix (b/415006268). Runtime and both KSP compilers stay aligned.
            // Published Room/SQLite AAR metadata requires compileSdk 34 / AGP 8.1.1;
            // this project uses 35 / 8.6.1. No database schema or history rewrite.
            api("androidx.room:room-runtime:2.8.5")
            api("androidx.sqlite:sqlite:2.6.2")

            // The -core artifact, not -preferences: the Android one carries the
            // Context delegate this code no longer uses, and only the core
            // module builds for the desktop.
            api("androidx.datastore:datastore-preferences-core:1.1.1")

            // TLS certificate generation only; connections use platform JSSE with exact peer pins.
            implementation("com.squareup.okhttp3:okhttp-tls:4.12.0")
            implementation("com.optimaize.languagedetector:language-detector:0.6") {
                exclude(group = "com.intellij", module = "annotations")
                // Version 0.6 reads profiles internally. Its published POM still declares JSONIC.
                exclude(group = "net.arnx", module = "jsonic")
            }
            implementation("com.google.guava:guava:33.4.8-android")
            runtimeOnly("org.slf4j:slf4j-nop:1.7.36")

            api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
            api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
        }

        androidMain.dependencies {
            // Same isolated envelope API, with the vendor-supported Android artifact.
            implementation("com.google.crypto.tink:tink-android:1.23.0")
            api("androidx.sqlite:sqlite-framework:2.6.2")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
        }

        desktopMain.dependencies {
            // No remote adapter or app setup is activated by this primitive.
            implementation("com.google.crypto.tink:tink:1.23.0")
            // SQLite compiled into the jar. Windows has none to borrow, and this
            // build enables FTS4, which the deck search needs.
            implementation("androidx.sqlite:sqlite-bundled:2.6.2")
            implementation(compose.desktop.currentOs)
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.9.0")
        }
    }
}

// Room's compiler runs once per target. add("kspAndroid", ...) rather than
// ksp(...): in a multiplatform project there is no single ksp configuration,
// and a dependency added to the wrong one is silently not applied -- the build
// then fails much later, complaining that the generated database class is
// missing.
dependencies {
    add("kspAndroid", "androidx.room:room-compiler:2.8.5")
    add("kspDesktop", "androidx.room:room-compiler:2.8.5")
}

ksp {
    // Still app/schemas. The schema history is committed, the workflow uploads
    // it as an artifact and then checks that git is clean; moving it would mean
    // moving all three of those and rewriting SchemaTest, for nothing. Both
    // targets generate the same file from the same entities, so they agree.
    arg("room.schemaLocation", "${rootProject.projectDir}/app/schemas")

    // Room 2.7 generates Kotlin DAO implementations rather than Java, and does
    // so by default. It is written down instead of left implicit because it
    // changes what a query returning no rows does: the generated Kotlin throws
    // where the generated Java returned null. Every single-row query in Daos.kt
    // already declares a nullable return -- lastAnswer, forDay, latest -- so
    // there is nothing here for it to break, and if a later one forgets, the
    // build fails instead of the phone.
    arg("room.generateKotlin", "true")
}

android {
    namespace = "dev.ikna.shared"
    compileSdk = 35

    defaultConfig {
        minSdk = 29
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Keep the Android resources beside the Android Kotlin rather than in a
    // src/main folder that has nothing else in it.
    sourceSets["main"].manifest.srcFile("src/androidMain/AndroidManifest.xml")
    sourceSets["main"].res.srcDir("src/androidMain/res")
}

val buildCommitOutputDir = layout.buildDirectory.dir("generated/buildCommit")
val generateBuildCommit by tasks.registering {
    val commit = providers.environmentVariable("GITHUB_SHA")
        .orElse(providers.provider {
            runCatching {
                val proc = ProcessBuilder("git", "rev-parse", "HEAD")
                    .directory(rootProject.projectDir)
                    .redirectErrorStream(true)
                    .start()
                val text = proc.inputStream.bufferedReader().readText().trim()
                if (proc.waitFor() == 0 && text.matches(Regex("[0-9a-fA-F]{7,40}"))) text else ""
            }.getOrDefault("")
        })
        .map { it.trim().lowercase().take(12) }
    inputs.property("commit", commit)
    outputs.dir(buildCommitOutputDir)
    doLast {
        val sha = commit.get()
        val file = buildCommitOutputDir.get().file("dev/ikna/data/update/BuildCommit.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            "package dev.ikna.data.update\n\nconst val IKNA_BUILD_COMMIT: String = \"$sha\"\n",
            Charsets.UTF_8
        )
    }
}

tasks.matching {
    it.name.startsWith("compile") && it.name.contains("Kotlin")
}.configureEach {
    dependsOn(generateBuildCommit)
}

tasks.matching { it.name.startsWith("ksp") }.configureEach {
    dependsOn(generateBuildCommit)
}
