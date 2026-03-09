import io.izzel.taboolib.gradle.*
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    java
    id("io.izzel.taboolib") version "2.0.30"
    id("org.jetbrains.kotlin.jvm") version "1.8.22"
}

taboolib {
    description {
        contributors {
            name("Aethera Team")
        }
        dependencies {
            name("RPGItems")                // 硬依赖
            name("AttributePlus").optional(true)  // 软依赖（属性同步）
            name("MythicMobs").optional(true)
        }
    }
    env {
        install(Bukkit, Kether, Database, Metrics, XSeries, CommandHelper)
        install(BukkitUI, BukkitHook, BukkitUtil)
        install(MinecraftEffect, MinecraftChat)
    }
    version { taboolib = "6.2.4" }
}

repositories {
    mavenLocal()
    mavenCentral()
    maven { url = uri("https://repo.tabooproject.org/repository/releases") }
}

dependencies {
    compileOnly("ink.ptms.core:v12006:12006:mapped")
    compileOnly("ink.ptms.core:v11904:11904:mapped")
    compileOnly("ink.ptms.core:v11400:11400")
    compileOnly("ink.ptms:nms-all:1.0.0")
    compileOnly(kotlin("stdlib"))
    // RPGItems API — 放到 libs/ 下
    compileOnly(fileTree("libs") { include("*.jar") })
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.withType<KotlinCompile> {
    kotlinOptions {
        jvmTarget = "1.8"
        freeCompilerArgs = listOf("-Xjvm-default=all")
    }
}

configure<JavaPluginConvention> {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}
