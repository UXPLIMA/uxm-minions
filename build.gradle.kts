plugins {
    id("uxm.paper-plugin")
}

group = "com.uxplima"
version = project.findProperty("projectVersion")?.toString() ?: "0.0.1-SNAPSHOT"

uxplima {
    slug = "minions"
}

repositories {
    maven("https://repo.extendedclip.com/releases/")
}

dependencies {
    implementation(uxm.uxmlib.common)
    implementation(uxm.uxmlib.command)
    implementation(uxm.uxmlib.item)
    implementation(uxm.uxmlib.gui)
    implementation(uxm.uxmlib.menu)
    implementation(uxm.uxmlib.condition)
    implementation(uxm.uxmlib.storage)
    implementation(uxm.uxmlib.integration)
    implementation(uxm.uxmlib.bedrock)
    implementation(uxm.uxmlib.packet)
    implementation(uxm.configurate.hocon)
    implementation(uxm.bstats.bukkit)
    compileOnly(libs.netty.transport)
    compileOnly(uxm.placeholderapi)
}
