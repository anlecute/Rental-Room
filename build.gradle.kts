// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
}

/** Writes a launcher into .git/hooks that runs the committed scripts/git-hooks/pre-push. */
abstract class InstallGitHooks : DefaultTask() {
    @get:Input
    abstract val hooksDir: Property<String>

    @TaskAction
    fun install() {
        val hook = File(hooksDir.get(), "pre-push")
        if (hook.exists() && MARKER !in hook.readText()) {
            throw GradleException("$hook already exists and is not ours. Move it away, then retry.")
        }
        hook.parentFile.mkdirs()
        hook.writeText(LAUNCHER)
        hook.setExecutable(true)
        logger.lifecycle("Installed $hook")
    }

    private companion object {
        const val MARKER = "rental-room pre-push launcher"
        val LAUNCHER =
            """
            #!/bin/sh
            # $MARKER: installed by ./gradlew installGitHooks
            hook="${"$"}(git rev-parse --show-toplevel)/scripts/git-hooks/pre-push"
            # Branches from before the hook existed have nothing to run.
            [ -f "${"$"}hook" ] || exit 0
            exec sh "${"$"}hook" "${"$"}@"

            """.trimIndent()
    }
}

tasks.register<InstallGitHooks>("installGitHooks") {
    group = "git hooks"
    description = "Installs the pre-push hook that runs ktlint, detekt and Android Lint."
    hooksDir = providers.exec {
        commandLine("git", "rev-parse", "--path-format=absolute", "--git-path", "hooks")
    }.standardOutput.asText.map { it.trim() }
}
