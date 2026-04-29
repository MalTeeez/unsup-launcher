plugins {
    java
}

group = "net.sxmaa"

val gitVersion: String by lazy {
    fun git(vararg args: String): String? = try {
        providers.exec { commandLine("git", *args) }
            .standardOutput.asText.get().trim().takeIf { it.isNotEmpty() }
    } catch (_: Exception) { null }

    val hash = git("rev-parse", "--short=10", "HEAD") ?: "unknown"
    val dirty = git("status", "--porcelain")?.isNotEmpty() ?: false
    val tag   = git("describe", "--tags", "--exact-match", "HEAD")

    when {
        tag != null && !dirty -> tag
        dirty                 -> "$hash-dirty"
        else                  -> hash
    }
}

version = gitVersion

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}

tasks.jar {
    manifest {
        attributes(
            "Premain-Class"          to "net.sxmaa.unsup.launcher.Bootstrap",
            "Can-Redefine-Classes"   to "false",
            "Can-Retransform-Classes" to "false",
        )
    }
}
