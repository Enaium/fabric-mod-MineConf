import net.fabricmc.loom.build.nesting.NestableJarGenerationTask
import org.gradle.util.internal.VersionNumber

plugins {
    id("cn.enaium.fabric-multi-game")
}

fmg {
    common.set(project(":core"))
}

val imguiVersion = libs.versions.fabricImGui.get()

subprojects {
    apply(plugin = "mod-publish")

    val includeAndExpose: Configuration by configurations.creating {
        exclude(module = "kotlin-stdlib")
        exclude(module = "kotlin-reflect")
    }

    configurations {
        named("include") {
            extendsFrom(includeAndExpose)
        }
    }

    val disableObfuscation = properties.getOrDefault("fabric.loom.disableObfuscation", false).toString().toBoolean()

    val minecraftVersion = properties["minecraft.version"]

    if (VersionNumber.parse(minecraftVersion.toString()) > VersionNumber.parse("1.7.10")) {
        // A patch of Minecraft needs no imgui build of its own, so the version it follows is overridable.
        // The version names the build it is, a dynamic one would end up in the POM, which Maven Central
        // rejects.
        val imguiMinecraftVersion =
            properties.getOrDefault("fabric.gui.imgui.minecraft.version", minecraftVersion).toString()
        dependencies.add(
            if (disableObfuscation) "implementation" else "modImplementation",
            // The game builds are published under the `mc` classifier, the core of the api is the one of
            // the same artifact without it.
            "cn.enaium:fabric-gui-imgui:${imguiMinecraftVersion}-${imguiVersion}:mc"
        )
    }

    afterEvaluate {

        val publishing = gradle.startParameter.taskNames.any {
            it.split(":").any { split -> split.startsWith("publishToMaven") }
        }

        fun include(dependency: Any) {
            if (publishing) {
                return
            }
            dependencies.add("includeAndExpose", dependency)
        }

        dependencies {
            include(libs.jackson)

            if (VersionNumber.parse(minecraftVersion.toString()) < VersionNumber.parse("1.14")) {
                include(libs.brigadier)
            }
        }

        tasks.named<NestableJarGenerationTask>("processIncludeJars") {
            from(includeAndExpose)
        }
    }
}