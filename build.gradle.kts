plugins {
    id("com.android.application") version "8.7.3" apply false
    id("com.android.library") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.jvm") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.0.21" apply false
}

tasks.register("verifyFeatureIsolation") {
    group = "verification"
    description = "Checks Gradle edges, source imports and pure domain/UI boundaries."

    doLast {
        val violations = mutableListOf<String>()
        val featureProjects = subprojects.filter { it.path.startsWith(":feature:") }
        val featurePackages = setOf(
            "auth", "home", "catalog", "productdetails", "cart", "wishlist",
            "checkout", "orders", "account", "reviews", "notifications", "support"
        )
        val featurePackagePattern = Regex(
            """com\.mmbazaar\.user\.(""" + featurePackages.joinToString("|") + """)(?:\.|\b)"""
        )
        val forbiddenDomainImports = Regex(
            """^(android\.|androidx\.|com\.android\.|com\.squareup\.okhttp3\.|retrofit2\.|io\.ktor\.|kotlinx\.serialization\.|androidx\.room\.|androidx\.datastore\.|org\.json\.|java\.net\.)"""
        )

        val featureGroups = featureProjects.map { it.path.split(":").getOrNull(2) }.toSet()
        featureGroups.forEach { group ->
            listOf("domain", "data", "ui").forEach { layer ->
                val expected = ":feature:$group:$group-$layer"
                if (featureProjects.none { it.path == expected }) {
                    violations += "Missing feature layer: $expected"
                }
            }
        }

        featureProjects.forEach { source ->
            val group = source.path.split(":").getOrNull(2).orEmpty()
            val layer = source.name.substringAfterLast("-", "")
            val ownPackage = if (group == "product-details") "productdetails" else group

            val declaredProjectDependencies = source.configurations.flatMap { configuration ->
                configuration.dependencies
                    .withType(org.gradle.api.artifacts.ProjectDependency::class.java)
                    .map { it.dependencyProject.path }
            }.toSet()
            val ownDomainPath = ":feature:$group:$group-domain"
            if ((layer == "data" || layer == "ui") && ownDomainPath !in declaredProjectDependencies) {
                violations += "${source.path} must depend on its own domain contract module"
            }

            source.configurations.forEach { configuration ->
                configuration.dependencies
                    .withType(org.gradle.api.artifacts.ProjectDependency::class.java)
                    .forEach { dependency ->
                        val target = dependency.dependencyProject
                        if (target.path.startsWith(":feature:")) {
                            val targetGroup = target.path.split(":").getOrNull(2)
                            if (group != targetGroup) {
                                violations += "${source.path} -> ${target.path} (cross-feature Gradle dependency)"
                            }
                            if (layer == "domain" && (target.name.endsWith("-data") || target.name.endsWith("-ui"))) {
                                violations += "${source.path} -> ${target.path} (domain can depend only on shared core contracts)"
                            }
                            if (layer == "data" && target.name.endsWith("-ui")) {
                                violations += "${source.path} -> ${target.path} (data cannot depend on UI)"
                            }
                            if (layer == "ui" && target.name.endsWith("-data")) {
                                violations += "${source.path} -> ${target.path} (UI cannot depend on data)"
                            }
                            if ((layer == "domain" || layer == "ui") &&
                                target.path in setOf(":core:core-network", ":core:core-datastore")) {
                                violations += "${source.path} -> ${target.path} (domain/UI cannot depend on infrastructure)"
                            }
                        }
                    }
            }

            if (layer == "domain") {
                if (source.plugins.hasPlugin("com.android.library") ||
                    source.plugins.hasPlugin("org.jetbrains.kotlin.android") ||
                    source.plugins.hasPlugin("org.jetbrains.kotlin.plugin.serialization")) {
                    violations += "${source.path} applies an Android/serialization plugin; domain must remain pure Kotlin"
                }
                source.configurations.forEach { configuration ->
                    configuration.dependencies.forEach { dependency ->
                        val groupId = dependency.group.orEmpty()
                        val artifact = dependency.name
                        val forbiddenGroup = setOf(
                            "androidx", "com.android", "com.squareup.okhttp3",
                            "com.squareup.retrofit2", "io.ktor"
                        ).any { groupId == it || groupId.startsWith("$it.") }
                        if (forbiddenGroup || artifact.contains("serialization", ignoreCase = true) ||
                            artifact.contains("room", ignoreCase = true) ||
                            artifact.contains("datastore", ignoreCase = true)) {
                            violations += "${source.path} -> $groupId:$artifact (framework dependency in domain)"
                        }
                    }
                }
            }

            val sourceFiles = source.fileTree(source.projectDir) {
                include("src/**/*.kt", "src/**/*.java")
                exclude("build/**")
            }
            sourceFiles.forEach { file ->
                val sourceText = file.readText()
                featurePackagePattern.findAll(sourceText).forEach { match ->
                    val referencedFeature = match.groupValues[1]
                    if (referencedFeature != ownPackage) {
                        violations += "${source.path} / ${file.relativeTo(source.projectDir)} references another feature package: $referencedFeature"
                    }
                }

                if (layer == "domain") {
                    sourceText.lineSequence().filter { it.trimStart().startsWith("import ") }.forEach { line ->
                        val imported = line.trim().removePrefix("import ").removePrefix("static ")
                        if (forbiddenDomainImports.containsMatchIn(imported) ||
                            imported.startsWith("com.mmbazaar.user.$ownPackage.data.") ||
                            imported.startsWith("com.mmbazaar.user.$ownPackage.ui.")) {
                            violations += "${source.path} / ${file.name}: forbidden domain import $imported"
                        }
                    }
                }

                if (layer == "domain" &&
                    Regex("""com\.mmbazaar\.user\.$ownPackage\.(data|ui)(?:\.|\b)""").containsMatchIn(sourceText)) {
                    violations += "${source.path} / ${file.name}: domain references its data/UI implementation"
                }

                if (layer == "data" &&
                    Regex("""com\.mmbazaar\.user\.$ownPackage\.ui(?:\.|\b)""").containsMatchIn(sourceText)) {
                    violations += "${source.path} / ${file.name}: data references its UI implementation"
                }

                if (layer == "ui") {
                    sourceText.lineSequence().filter { it.trimStart().startsWith("import ") }.forEach { line ->
                        val imported = line.trim().removePrefix("import ")
                        if (imported.startsWith("com.mmbazaar.user.$ownPackage.data.") ||
                            imported.startsWith("com.mmbazaar.user.core.network.") ||
                            imported.startsWith("com.mmbazaar.user.core.datastore.") ||
                            imported.startsWith("okhttp3.") || imported.startsWith("retrofit2.") ||
                            imported.startsWith("io.ktor.")) {
                            violations += "${source.path} / ${file.name}: UI imports infrastructure/data implementation $imported"
                        }
                    }
                    source.configurations.forEach { configuration ->
                        configuration.dependencies.forEach { dependency ->
                            val groupId = dependency.group.orEmpty()
                            val artifact = dependency.name.lowercase()
                            if (groupId in setOf("com.squareup.okhttp3", "com.squareup.retrofit2", "io.ktor", "org.json") ||
                                artifact.contains("serialization") || artifact.contains("retrofit") ||
                                artifact.contains("okhttp") || artifact.contains("ktor")) {
                                violations += "${source.path} -> $groupId:$artifact (network/serialization dependency in UI)"
                            }
                        }
                    }
                }
            }
        }

        subprojects.filter { it.path.startsWith(":core:") }.forEach { core ->
            core.fileTree(core.projectDir) {
                include("src/**/*.kt", "src/**/*.java")
                exclude("build/**")
            }.forEach { file ->
                featurePackagePattern.findAll(file.readText()).forEach { match ->
                    violations += "${core.path} / ${file.relativeTo(core.projectDir)} references feature package ${match.groupValues[1]}"
                }
            }
            core.configurations.forEach { configuration ->
                configuration.dependencies
                    .withType(org.gradle.api.artifacts.ProjectDependency::class.java)
                    .forEach { dependency ->
                        if (dependency.dependencyProject.path.startsWith(":feature:")) {
                            violations += "${core.path} -> ${dependency.dependencyProject.path} (core cannot depend on features)"
                        }
                    }
            }
        }

        if (violations.isNotEmpty()) {
            throw GradleException("Feature isolation violations found:\n" + violations.distinct().joinToString("\n"))
        }
        logger.lifecycle(
            "Feature isolation checks passed: ${featureProjects.size} feature modules across ${featureGroups.size} feature groups."
        )
    }
}
