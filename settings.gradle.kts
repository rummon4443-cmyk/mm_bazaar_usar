pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "MMBazaarUser"

include(":app")

// Shared infrastructure. Keep these modules limited to code used by multiple features.
include(
    ":core:core-model",
    ":core:core-common",
    ":core:core-network",
    ":core:core-datastore",
    ":core:core-design"
)

// Catalog domain was extracted in the existing catalog-domain work.
// Map the new Gradle path to its current directory until the physical folder move.
include(":feature:catalog:catalog-domain")
project(":feature:catalog:catalog-domain").projectDir = file("feature/catalog-domain")
