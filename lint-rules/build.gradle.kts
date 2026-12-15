plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
        allWarningsAsErrors = true
    }
}

ktlint {
    version = libs.versions.ktlint.get()
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
}

dependencies {
    // Android Lint provides its own API at runtime.
    compileOnly(libs.lint.api)
    detektPlugins(libs.compose.rules.detekt)
    testImplementation(libs.junit)
    testImplementation(libs.lint.api)
    testImplementation(libs.lint.tests)
}

tasks.jar {
    manifest {
        attributes("Lint-Registry-v2" to "com.example.rentalapp.lint.RentalAppIssueRegistry")
    }
}

// The plain detekt task skips every rule that needs type information, such as UnusedPrivateFunction.
tasks.named("detekt") {
    dependsOn("detektMain", "detektTest")
}
