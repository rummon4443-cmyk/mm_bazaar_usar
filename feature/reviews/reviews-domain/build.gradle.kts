plugins { id("org.jetbrains.kotlin.jvm") }

kotlin { jvmToolchain(17) }

dependencies {
    implementation(project(":core:core-model"))
    implementation(project(":core:core-common"))
    testImplementation(kotlin("test"))
}
