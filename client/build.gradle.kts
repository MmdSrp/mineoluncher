plugins {
    java
    id("gg.essential.loom") version "0.10.0.5"
    id("dev.architectury.architectury-pack200") version "0.1.3"
}

base { archivesName.set("mineo-client") }
java { toolchain.languageVersion.set(JavaLanguageVersion.of(8)) }
sourceSets.main { java.srcDir("src/core/java") }
loom { forge { pack200Provider.set(dev.architectury.pack200.java.Pack200Adapter()) } }

repositories { mavenCentral() }
dependencies {
    minecraft("com.mojang:minecraft:1.8.9")
    mappings("de.oceanlabs.mcp:mcp_stable:22-1.8.9")
    forge("net.minecraftforge:forge:1.8.9-11.15.1.2318-1.8.9")
}
tasks.withType<JavaCompile> { options.encoding = "UTF-8" }
