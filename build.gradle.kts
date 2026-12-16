import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.testing.Test

plugins {
    java
}

val modGroup: String by project
val modName: String by project
val modVersion: String by project
val modDescription: String by project
val modAuthor: String by project
val modMainClass: String by project
val hytaleServerVersion: String by project
val hytaleDataDir: String by project
val compileJdkHome: String by project

group = "com.kuatrogs.betterchests"
version = modVersion

val hytaleServerJar = file("$hytaleDataDir/install/release/package/game/latest/Server/HytaleServer.jar")
val hytaleModsDir = file("$hytaleDataDir/UserData/Mods")
val jdk27Dir = file(compileJdkHome)

repositories {
    mavenCentral()
}

dependencies {
    if (hytaleServerJar.exists()) {
        compileOnly(files(hytaleServerJar))
        testImplementation(files(hytaleServerJar))
    } else {
        logger.warn("HytaleServer.jar not found at: ${hytaleServerJar.absolutePath}")
    }

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(25)
    if (jdk27Dir.exists()) {
        options.isFork = true
        options.forkOptions.javaHome = jdk27Dir
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    if (jdk27Dir.exists()) {
        executable = file("$compileJdkHome/bin/java").absolutePath
    }
}

tasks.processResources {
    val props = mapOf(
        "modGroup" to modGroup,
        "modName" to modName,
        "modVersion" to modVersion,
        "modDescription" to modDescription,
        "modAuthor" to modAuthor,
        "modMainClass" to modMainClass,
        "hytaleServerVersion" to hytaleServerVersion
    )
    inputs.properties(props)
    filesMatching("manifest.json") {
        expand(props)
    }
}

tasks.jar {
    archiveBaseName.set(modName)
    archiveVersion.set(modVersion)
}

tasks.register<Copy>("deployMod") {
    group = "hytale"
    description = "Builds and deploys BetterChests JAR into Hytale Flatpak UserData/Mods/"
    dependsOn(tasks.jar)
    from(tasks.jar.flatMap { it.archiveFile })
    into(hytaleModsDir)
    doLast {
        println("Deployed ${tasks.jar.get().archiveFileName.get()} to ${hytaleModsDir.absolutePath}")
    }
}

val clientContainerPanelUi = file("$hytaleDataDir/install/release/package/game/latest/Client/Data/Game/Interface/InGame/Pages/Inventory/ContainerPanel.ui")

tasks.register("patchClientScroll") {
    group = "hytale"
    description = "Adds native 6-row scrolling to Hytale client ContainerPanel.ui (creates .bak backup first)"
    doLast {
        if (!clientContainerPanelUi.exists()) {
            throw GradleException("ContainerPanel.ui not found at: ${clientContainerPanelUi.absolutePath}")
        }
        val backup = file("${clientContainerPanelUi.absolutePath}.bak")
        if (!backup.exists()) {
            clientContainerPanelUi.copyTo(backup)
        }
        val content = clientContainerPanelUi.readText()
        if (content.contains("ShowScrollbar: true;")) {
            println("ContainerPanel.ui already has native 6-row scroll patch.")
            return@doLast
        }
        val target = """  #Content {
    LayoutMode: Full;

    ItemGrid #ItemGrid {
      SlotsPerRow: ${'$'}InGame.@DefaultItemSlotsPerRow;
      Style: ${'$'}InGame.@DefaultItemGridStyle;
      Background: ${'$'}InGame.@DefaultItemGridBackground;
      Padding: ${'$'}InGame.@DefaultItemGridPadding;
    }
  }"""
        val replacement = """  #Content {
    LayoutMode: Top;

    Group {
      Anchor: (Height: ${'$'}InGame.@DefaultItemSlotSize * 6 + ${'$'}InGame.@DefaultItemSlotSpacing * 5 + ${'$'}InGame.@DefaultItemGridPadding * 2);

      ItemGrid #ItemGrid {
        SlotsPerRow: ${'$'}InGame.@DefaultItemSlotsPerRow;
        Style: ${'$'}InGame.@DefaultItemGridStyle;
        ScrollbarStyle: ${'$'}Common.@TranslucentScrollbarStyle;
        ShowScrollbar: true;
        Background: ${'$'}InGame.@DefaultItemGridBackground;
        Padding: ${'$'}InGame.@DefaultItemGridPadding;
        KeepScrollPosition: true;
      }
    }
  }"""
        val normalized = content.replace("\r\n", "\n")
        if (!normalized.contains(target)) {
            throw GradleException("Could not match expected #Content block in ContainerPanel.ui")
        }
        clientContainerPanelUi.writeText(normalized.replace(target, replacement))
        println("Patched ContainerPanel.ui with native 6-row scroll.")
    }
}

tasks.register("restoreClientScroll") {
    group = "hytale"
    description = "Restores original vanilla ContainerPanel.ui from .bak backup"
    doLast {
        val backup = file("${clientContainerPanelUi.absolutePath}.bak")
        if (!backup.exists()) {
            throw GradleException("Backup not found at: ${backup.absolutePath}")
        }
        backup.copyTo(clientContainerPanelUi, overwrite = true)
        println("Restored vanilla ContainerPanel.ui from backup.")
    }
}
