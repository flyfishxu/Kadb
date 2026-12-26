import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    id("com.vanniktech.maven.publish")
    id("signing")
}

kotlin {
    compilerOptions {
        languageVersion.set(KotlinVersion.KOTLIN_2_2)
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
            freeCompilerArgs.add("-Xjdk-release=17")
        }
    }

    android {
        namespace = "com.flyfishxu.kadb"
        compileSdk = 36
        minSdk = 23

        compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
        withJava()
        withHostTest {}
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlin.stdlib)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.bcprov)
            implementation(libs.bcpkix)
            api(libs.okio)
        }
        androidMain.dependencies {
            implementation(libs.spake2)
            implementation(libs.documentfile)
            implementation(libs.hiddenapibypass)
        }

        jvmMain.dependencies {
            implementation(libs.spake2)
            // Only desktop USB needs this Java 25 backend.
            compileOnly(libs.java.does.usb)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }

        jvmTest.dependencies {
            implementation(libs.conscrypt.java)
            implementation(libs.java.does.usb)
        }
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

signing {
    useGpgCmd()
}

providers.gradleProperty("workspaceMavenRepository").orNull?.let { repositoryPath ->
    publishing.repositories.maven {
        name = "workspace"
        url = uri(repositoryPath)
    }
}

mavenPublishing {
    publishToMavenCentral()
    if (providers.gradleProperty("signAllPublications").map { it.toBoolean() }.orElse(true).get()) {
        signAllPublications()
    }

    coordinates("com.flyfishxu", "kadb", "2.1.5")

    pom {

        name.set("Kadb")
        description.set("A modern and versatile Kotlin Multiplatform ADB client library that simplifies the interaction with Android devices.")
        url.set("https://github.com/flyfishxu/Kadb.git")

        licenses {
            license {
                name.set("Apache License 2.0")
                url.set("http://www.apache.org/licenses/LICENSE-2.0.txt")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("flyfishxu")
                name.set("Flyfish Xu")
                url.set("https://github.com/flyfishxu")
                organization.set("Flyfish Studio")
                email.set("flyfishxu@outlook.com")
            }
        }
        scm {
            connection.set("scm:git:git://github.com/flyfishxu/Kadb.git")
            developerConnection.set("scm:git:ssh://github.com/flyfishxu/Kadb.git")
            url.set("https://github.com/flyfishxu/Kadb.git")
        }
    }
}

// Explicit hardware task; plain jvmTest never enumerates or claims USB devices.
val desktopUsbTestCompilation = kotlin.targets.getByName("jvm").compilations.getByName("test")
tasks.register<JavaExec>("desktopUsbSmoke") {
    group = "verification"
    description = "Enumerate desktop USB devices, or test the device selected by -PusbSerial"
    dependsOn("jvmTestClasses")
    classpath(desktopUsbTestCompilation.output.allOutputs, desktopUsbTestCompilation.runtimeDependencyFiles)
    mainClass.set("com.flyfishxu.kadb.usb.DesktopUsbSmoke")
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    args(providers.gradleProperty("usbSerial").orElse("").get(),
        providers.gradleProperty("usbKey").orElse("").get(),
        providers.gradleProperty("usbApk").orElse("").get())
}
