import java.net.URI
import java.util.zip.ZipInputStream

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// CI creates an ephemeral PKCS12 from the PEM secrets. No signing material is stored
// in the repository; local builds remain unsigned unless these environment variables exist.
val releaseStoreFile = System.getenv("ANDROID_SIGNING_STORE_FILE")
val releaseStorePassword = System.getenv("ANDROID_SIGNING_STORE_PASSWORD")
val releaseKeyPassword = System.getenv("ANDROID_SIGNING_KEY_PASSWORD")
val releaseKeyAlias = System.getenv("ANDROID_SIGNING_KEY_ALIAS")


val nodeMobileVersion = "18.20.4"
val nodeMobileDir = layout.projectDirectory.dir("node-mobile").asFile
val nodeMobileZip = layout.buildDirectory.file("node-mobile/nodejs-mobile-v$nodeMobileVersion-android.zip")

val prepareNodeMobile by tasks.registering {
    outputs.dir(nodeMobileDir)
    doLast {
        val root = nodeMobileDir.toPath()
        val required = listOf("bin/arm64-v8a/libnode.so", "include/node/node.h")
        if (!required.all { root.resolve(it).toFile().isFile }) {
            nodeMobileDir.deleteRecursively()
            nodeMobileDir.mkdirs()
            val archive = nodeMobileZip.get().asFile
            archive.parentFile.mkdirs()
            URI("https://github.com/nodejs-mobile/nodejs-mobile/releases/download/v$nodeMobileVersion/nodejs-mobile-v$nodeMobileVersion-android.zip")
                .toURL().openStream().use { input ->
                    archive.outputStream().use { output -> input.copyTo(output) }
                }
            ZipInputStream(archive.inputStream().buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val normalized = entry.name.replace('\\\\', '/').trimStart('/')
                    val marker = listOf("bin/", "include/").firstOrNull { normalized.contains(it) }
                    if (marker != null) {
                        val relative = normalized.substring(normalized.indexOf(marker))
                        val target = root.resolve(relative).normalize()
                        require(target.startsWith(root)) { "Unsafe Node.js Mobile archive path" }
                        if (entry.isDirectory) {
                            target.toFile().mkdirs()
                        } else {
                            target.parent.toFile().mkdirs()
                            target.toFile().outputStream().use { output -> zip.copyTo(output) }
                        }
                    }
                    zip.closeEntry()
                }
            }
            check(required.all { root.resolve(it).toFile().isFile }) {
                "Node.js Mobile archive did not contain the expected Android binaries and headers."
            }
        }
    }
}

tasks.configureEach {
    if (name.startsWith("configureCMake") || name.startsWith("buildCMake") ||
        (name.contains("NativeLibs") && name.startsWith("merge"))) {
        dependsOn(prepareNodeMobile)
    }
}

android {
    namespace = "dev.rpkbuilder"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.rpkbuilder"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
        externalNativeBuild { cmake { cppFlags += "-std=c++17"; arguments += "-DANDROID_STL=c++_shared" } }
    }

    signingConfigs {
        if (!releaseStoreFile.isNullOrBlank()) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storeType = "PKCS12"
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            if (!releaseStoreFile.isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    sourceSets.getByName("main").jniLibs.srcDir("node-mobile/bin")
    externalNativeBuild {
        cmake {
            path = file("CMakeLists.txt")
            version = "3.22.1"
        }
    }

    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
