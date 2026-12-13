plugins {
    id("com.android.application") version "8.7.3" apply false
    id("com.android.library") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.jvm") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.0.21" apply false
}


// Guard the architectural boundary: feature modules may only depend on
// modules in their own feature group, never on another feature's internals.
tasks.register("verifyFeatureIsolation") {
    group = "verification"
    description = "Checks feature-to-feature dependency isolation and pure domain boundaries."

    doLast {
        val violations = mutableListOf<String>()
        val featureProjects = subprojects.filter { it.path.startsWith(":feature:") }

        featureProjects.forEach { source ->
            val sourceGroup = source.path.split(":").take(3).joinToString(":")
            source.configurations.forEach { configuration ->
                configuration.dependencies
                    .withType(org.gradle.api.artifacts.ProjectDependency::class.java)
                    .forEach { dependency ->
                        val target = dependency.dependencyProject
                        if (target.path.startsWith(":feature:")) {
                            val targetGroup = target.path.split(":").take(3).joinToString(":")
                            if (sourceGroup != targetGroup) {
                                violations += "${source.path} -> ${target.path} (cross-feature dependency)"
                            }
                        }
                    }
            }

            if (source.name.endsWith("-domain")) {
                if (source.plugins.hasPlugin("com.android.library") ||
                    source.plugins.hasPlugin("org.jetbrains.kotlin.android")) {
                    violations += "${source.path} applies an Android plugin; domain must remain pure Kotlin/JVM"
                }

                val forbiddenGroups = setOf(
                    "androidx", "com.android", "com.squareup.okhttp3",
                    "io.ktor", "androidx.room"
                )
                source.configurations.forEach { configuration ->
                    configuration.dependencies.forEach { dependency ->
                        val group = dependency.group.orEmpty()
                        if (forbiddenGroups.any { group == it || group.startsWith("$it.") }) {
                            violations += "${source.path} -> ${dependency.group}:${dependency.name} (Android/framework dependency in domain)"
                        }
                    }
                }
            }
        }

        if (violations.isNotEmpty()) {
            throw GradleException(
                "Feature isolation violations found:\\n" + violations.joinToString("\\n")
            )
        }

        logger.lifecycle("Feature isolation checks passed for ${featureProjects.size} feature modules.")
    }
}
