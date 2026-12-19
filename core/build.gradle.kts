import org.gradle.api.tasks.JavaExec

plugins {
    id("org.jetbrains.kotlin.jvm")
}

// CoreTests.kt is a main()-based assertion runner (no JUnit): wire it as a
// JavaExec task so `:core:test` actually executes the checks instead of
// silently running zero tests.
tasks.register<JavaExec>("coreChecks") {
    group = "verification"
    description = "Runs the main()-based core checks (CoreTests.kt)"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.resano.rasana.core.CoreTestsKt")
}

tasks.named("test") {
    dependsOn("coreChecks")
}

kotlin {
    jvmToolchain(21)
}
