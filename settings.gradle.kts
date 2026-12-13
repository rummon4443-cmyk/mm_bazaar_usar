pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "MMBazaarUser"

include(":app")
include(
    ":core:core-model",
    ":core:core-common",
    ":core:core-network",
    ":core:core-datastore",
    ":core:core-design"
)

// Catalog domain source currently lives at feature/catalog-domain; keep its
// existing source path while exposing the final nested Gradle project path.
include(":feature:catalog:catalog-domain")
project(":feature:catalog:catalog-domain").projectDir = file("feature/catalog-domain")

include(":feature:auth:auth-domain")
include(":feature:auth:auth-data")
include(":feature:auth:auth-ui")
include(":feature:home:home-domain")
include(":feature:home:home-data")
include(":feature:home:home-ui")
include(":feature:catalog:catalog-domain")
include(":feature:catalog:catalog-data")
include(":feature:catalog:catalog-ui")
include(":feature:product-details:product-details-domain")
include(":feature:product-details:product-details-data")
include(":feature:product-details:product-details-ui")
include(":feature:cart:cart-domain")
include(":feature:cart:cart-data")
include(":feature:cart:cart-ui")
include(":feature:wishlist:wishlist-domain")
include(":feature:wishlist:wishlist-data")
include(":feature:wishlist:wishlist-ui")
include(":feature:checkout:checkout-domain")
include(":feature:checkout:checkout-data")
include(":feature:checkout:checkout-ui")
include(":feature:orders:orders-domain")
include(":feature:orders:orders-data")
include(":feature:orders:orders-ui")
include(":feature:account:account-domain")
include(":feature:account:account-data")
include(":feature:account:account-ui")
include(":feature:reviews:reviews-domain")
include(":feature:reviews:reviews-data")
include(":feature:reviews:reviews-ui")
include(":feature:notifications:notifications-domain")
include(":feature:notifications:notifications-data")
include(":feature:notifications:notifications-ui")
include(":feature:support:support-domain")
include(":feature:support:support-data")
include(":feature:support:support-ui")
