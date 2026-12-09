plugins {
    java
    alias(libs.plugins.kotlin)
}

dependencies {
    api(libs.jackson)
    implementation(libs.fabric.kotlin)
    implementation(libs.imgui.java.binding)
    implementation(libs.imgui.java.natives.windows)
    implementation(libs.imgui.java.natives.linux)
    implementation(libs.imgui.java.natives.macos)

    // The api of the ImGui integration, the mod brings it at runtime, the tests need it to load the font.
    compileOnly(libs.fabric.gui.imgui.api)
    testImplementation(libs.fabric.gui.imgui.api)

    api(libs.brigadier)
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation(libs.imgui.java.app)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    // The gui test opens a window with GLFW, which has to run on the first thread on macOS.
    if (System.getProperty("os.name").lowercase().contains("mac")) {
        jvmArgs("-XstartOnFirstThread")
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}

kotlin {
    jvmToolchain(8)
}