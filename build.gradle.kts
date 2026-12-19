// Build script for one Minecraft version and loader. Stonecutter applies it to each version in
// settings.gradle.kts, with that version's versions/<minecraft>-<loader>/gradle.properties.
plugins {
    // Fabric or Forge, from loom.platform in the version's gradle.properties
    id("dev.architectury.loom")
}

val mc = sc.current.version
fun prop(name: String) = property(name).toString()
val javaVersion = prop("java_version").toInt()
val loader = prop("loom.platform")
val fabric = loader == "fabric"

version = "${prop("mod_version")}+mc$mc"
group = prop("maven_group")

base {
    // theatrical-stagedesk-fabric-<version>+mc<minecraft>.jar, theatrical-stagedesk-forge-... on Forge
    archivesName = "${prop("archives_base_name")}-$loader"
}

// The loader's own entry point and metadata (platform/<loader>), beside the shared src/main
sourceSets.main {
    java.srcDir(rootProject.file("platform/$loader/java"))
    resources.srcDir(rootProject.file("platform/$loader/resources"))
}

// 1.19.2 names a few classes differently; src/ uses the 1.20.1 names, and stand-ins in compat/ for 1.19.2
stonecutter {
    replacements {
        string(mc == "1.19.2") {
            replace("org.joml.Matrix4f", "com.mojang.math.Matrix4f")
        }
        string(mc == "1.19.2") {
            replace("org.joml.Matrix3f", "com.mojang.math.Matrix3f")
        }
        string(mc == "1.19.2") {
            replace("org.joml.Vector3f", "com.mojang.math.Vector3f")
        }
        string(mc == "1.19.2") {
            replace("com.mojang.math.Axis", "dev.tonyd365.stagedesk.compat.Axis")
        }
        string(mc == "1.19.2") {
            replace("net.minecraft.client.gui.GuiGraphics", "dev.tonyd365.stagedesk.compat.GuiGraphics")
        }
        string(mc == "1.19.2") {
            replace("net.minecraft.core.registries.Registries", "dev.tonyd365.stagedesk.compat.Registries")
        }
        string(mc == "1.19.2") {
            replace("net.minecraft.core.registries.BuiltInRegistries", "dev.tonyd365.stagedesk.compat.BuiltInRegistries")
        }
        string(mc == "1.19.2") {
            replace("player.level()", "player.level")
        }
        string(mc == "1.19.2") {
            replace("be.getBlockPos().getCenter()", "net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos())")
        }
        string(mc == "1.19.2") {
            replace("pos.getCenter()", "net.minecraft.world.phys.Vec3.atCenterOf(pos)")
        }
        string(mc == "1.19.2") {
            replace("net.minecraft.core.BlockPos.containing(", "new net.minecraft.core.BlockPos(")
        }
        string(mc == "1.19.2") {
            replace("BlockBehaviour.Properties.of()", "BlockBehaviour.Properties.of(net.minecraft.world.level.material.Material.METAL)")
        }
    }
}

repositories {
    mavenCentral()
    maven("https://api.modrinth.com/maven") {
        name = "Modrinth"
        content { includeGroup("maven.modrinth") }
    }
    maven("https://maven.architectury.dev/")
    maven("https://maven.minecraftforge.net/")
    maven("https://mvn.imabad.dev/repository/maven-releases/") {
        name = "Theatrical"
        content { includeGroup("ch.bildspur") }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$mc")
    mappings(loom.officialMojangMappings())
    if (fabric) {
        modImplementation("net.fabricmc:fabric-loader:${prop("loader_version")}")
        modImplementation("net.fabricmc.fabric-api:fabric-api:${prop("fabric_version")}")
    } else {
        "forge"("net.minecraftforge:forge:${prop("forge_version")}")
    }

    // Theatrical (DMX, fixtures) and Architectury, which it is built on; both present at runtime
    modImplementation("maven.modrinth:theatrical:${prop("theatrical_version")}")
    modImplementation("maven.modrinth:architectury-api:${prop("architectury_version")}")
    // -Pextralights=true: Theatrical: Extra Lights in the dev run, for the self test of its profile pack (not a dependency)
    if (mc == "1.20.1" && fabric && findProperty("extralights") == "true") {
        modLocalRuntime("maven.modrinth:theatrical-extra-lights:vRBqaKyL")
    }
    // Theatrical's own libraries (nested in its jar, which the dev run does not unpack; Theatrical for
    // 1.19.2 has them unpacked in its jar already)
    if (mc == "1.19.2") {
    } else if (fabric) {
        "localRuntime"("org.yaml:snakeyaml:2.7")
        "localRuntime"("ch.bildspur:artnet4j:0.6.3")
    } else {
        // Forge's dev run loads plain libraries only from this configuration
        // (without their own dependencies: artnet4j's JAXB would make the module layer fail)
        "forgeRuntimeLibrary"("org.yaml:snakeyaml:2.7") { isTransitive = false }
        "forgeRuntimeLibrary"("ch.bildspur:artnet4j:0.6.3") { isTransitive = false }
    }
    // Sodium's vertex API (Embeddium on Forge carries the same), for the desk's cached drawing to accept
    // Sodium's fast text path (optional at runtime)
    if (mc == "1.19.2") {
        // Sodium 0.4 (1.19.2) has no vertex API: the desk draws with the game's own buffers there
    } else if (!fabric || findProperty("sodium") != "true") {
        modCompileOnly("maven.modrinth:sodium:mc1.20.1-0.5.13-fabric")
    } else {
        modImplementation("maven.modrinth:sodium:mc1.20.1-0.5.13-fabric")
        modLocalRuntime("maven.modrinth:iris:1.7.6+1.20.1")
        "localRuntime"("org.antlr:antlr4-runtime:4.13.2")
        "localRuntime"("io.github.douira:glsl-transformer:2.0.2")
        "localRuntime"("org.anarres:jcpp:1.4.14")
    }
}

tasks.processResources {
    val props = if (fabric) mapOf(
        "version" to project.version.toString(),
        "minecraft" to prop("dep_minecraft"),
        "fabricloader" to prop("dep_fabricloader"),
        "theatrical" to prop("dep_theatrical"),
        "java" to ">=$javaVersion",
        "architectury" to prop("dep_architectury"),
    ) else mapOf(
        "version" to project.version.toString(),
        "forge" to prop("dep_forge"),
        "minecraft" to prop("dep_minecraft_forge"),
        "architectury" to prop("dep_architectury_forge"),
        "pack_format" to prop("pack_format"),
    )
    inputs.properties(props)
    filesMatching(listOf("fabric.mod.json", "META-INF/mods.toml", "pack.mcmeta")) {
        expand(props)
    }
    // Eos desk font: Inter, falling back to the vanilla font (CJK etc.); the fallback syntax differs per version
    val fallback = if (!mc.startsWith("1.19")) "{\"type\": \"reference\", \"id\": \"minecraft:default\"}"
        else "{\"type\": \"legacy_unicode\", \"sizes\": \"minecraft:font/glyph_sizes.bin\", \"template\": \"minecraft:font/unicode_page_%s.png\"}"
    inputs.property("fontFallback", fallback)
    filesMatching("assets/stagedesk/font/eos.json") {
        expand(mapOf("fallback" to fallback))
    }
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.toVersion(javaVersion)
    targetCompatibility = JavaVersion.toVersion(javaVersion)
    // Each version compiles and runs on the Java it targets: 17 (1.20.1), 21 (1.21.1), 25 (26.x)
    toolchain {
        languageVersion = JavaLanguageVersion.of(javaVersion)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xmaxerrs", "2000"))
    options.release = javaVersion
}

tasks.jar {
    val name = base.archivesName.get()
    inputs.property("archivesName", name)
    from(rootProject.file("LICENSE")) {
        rename { "${it}_$name" }
    }
}

loom {
    if (!fabric) {
        forge {
            mixinConfig("stagedesk.mixins.json")
        }
    }
    // run/<minecraft> on Fabric (the worlds of earlier test runs), run/<minecraft>-forge on Forge
    val runName = if (fabric) mc else "$mc-$loader"
    runs {
        named("client") {
            runDir = rootProject.file("run/$runName").relativeTo(projectDir).path
            vmArg("-Dstagedesk.nobake=" + (findProperty("nobake") ?: "false"))
            vmArg("-Dstagedesk.selftest=" + (findProperty("selftest") ?: "false"))
            vmArg("-Dstagedesk.docshots=" + (findProperty("docshots") ?: "false"))
            // the self-test window never shows on the screen (-Phidden=false to see it)
            vmArg("-Dstagedesk.hidden=" + (findProperty("hidden") ?: findProperty("selftest") ?: "false"))
            programArgs("--username", "SelfTest")
        }
        named("server") {
            runDir = rootProject.file("run/$runName-server").relativeTo(projectDir).path
        }
    }
}

// Sodium refuses the dev run's LWJGL 3.3.2 snapshot; the Sodium test run uses the game's own 3.3.1
if (findProperty("sodium") == "true") {
    configurations.configureEach {
        resolutionStrategy.eachDependency { if (requested.group == "org.lwjgl") useVersion("3.3.1") }
    }
}

// Dev runs: no first-run accessibility screen (it stops the self-test) and no sound, in the run folder's options.
tasks.matching { it.name == "runClient" }.configureEach {
    doFirst {
        val dir = rootProject.file("run/" + (if (fabric) mc else "$mc-$loader"))
        dir.mkdirs()
        val f = dir.resolve("options.txt")
        val set = mapOf("onboardAccessibility" to "false", "soundCategory_master" to "0.0")
        val lines = if (f.exists()) f.readLines().filterNot { l -> set.keys.any { l.startsWith("$it:") } } else emptyList()
        f.writeText((lines + set.map { "${it.key}:${it.value}" }).joinToString("\n") + "\n")
        if (!fabric) {
            // Forge opens its own loading window before the game's (which the self-test creates invisible): off
            val fml = dir.resolve("config/fml.toml")
            fml.parentFile.mkdirs()
            val keep = if (fml.exists()) fml.readLines().filterNot { it.trim().startsWith("earlyWindowControl") } else emptyList()
            fml.writeText((keep + "earlyWindowControl = false").joinToString("\n") + "\n")
        }
    }
}
