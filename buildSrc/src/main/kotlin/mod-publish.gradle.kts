import me.modmuss50.mpp.PublishModTask
import org.gradle.util.internal.VersionNumber

plugins {
    java
    id("me.modmuss50.mod-publish-plugin")
    id("com.vanniktech.maven.publish")
}

afterEvaluate {
    publishMods {
        val disableObfuscation = properties.getOrDefault("fabric.loom.disableObfuscation", false).toString().toBoolean()
        file = tasks.named<AbstractArchiveTask>(if (disableObfuscation) "jar" else "remapJar").get().archiveFile.get()
        type = STABLE
        displayName = "MineConf ${project.version}"
        changelog = rootProject.file("changelog.md").readText(Charsets.UTF_8)
        val version = VersionNumber.parse(properties["minecraft.version"].toString())
        // Modrinth only takes the fabric loader from 18w43b (1.14) on, so a version below it is published
        // as legacy fabric, the loader such a build is written against anyway.
        val modrinthPublishing = gradle.startParameter.taskNames.any {
            it.substringAfterLast(':').let { name -> name == "publishModrinth" || name == "publishMods" }
        }
        modLoaders.add(
            if (modrinthPublishing && version < VersionNumber.parse("1.14.4")) "legacy-fabric" else "fabric"
        )

        val modern = version >= VersionNumber.parse("1.14")

        curseforge {
            projectId = "1486586"
            accessToken = providers.gradleProperty("curseforge.token")
            minecraftVersions.add(property("minecraft.version").toString())
            clientRequired = true
            serverRequired = true
            requires("fabric-language-kotlin", if (modern) "fabric-api" else "legacy-fabric-api")
            optional("fabric-gui-imgui")
        }

        modrinth {
            projectId = "NfULUoHI"
            accessToken = providers.gradleProperty("modrinth.token")
            minecraftVersions.add(property("minecraft.version").toString())
            requires("fabric-language-kotlin", if (modern) "fabric-api" else "legacy-fabric-api")
            optional("fabric-gui-imgui")
        }

        github {
            repository = "Enaium/fabric-mod-MineConf"
            accessToken = providers.gradleProperty("github.token")
            commitish = "master"
        }

        tasks.withType<PublishModTask>().configureEach {
            dependsOn(tasks.named(if (disableObfuscation) "jar" else "remapJar"))
        }
    }
}

mavenPublishing {

    publishToMavenCentral(automaticRelease = true)

    signAllPublications()

    coordinates(
        groupId = project.group.toString(),
        artifactId = rootProject.name,
        version = project.version.toString()
    )

    pom {
        name = "MineConf"
        description = "Minecraft Config Library"
        url = "https://github.com/Enaium/fabric-mod-MineConf"
        licenses {
            license {
                name = "The Apache License, Version 2.0"
                url = "http://www.apache.org/licenses/LICENSE-2.0.txt"
            }
        }
        developers {
            developer {
                name = "Enaium"
                url = "https://github.com/Enaium"
            }
        }
        scm {
            connection.set("scm:git:git://github.com/Enaium/fabric-mod-MineConf.git")
            developerConnection.set("scm:git:ssh://github.com/Enaium/fabric-mod-MineConf.git")
            url.set("https://github.com/Enaium/fabric-mod-MineConf")
        }
    }
}