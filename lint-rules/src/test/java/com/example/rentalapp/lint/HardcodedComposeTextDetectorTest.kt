package com.example.rentalapp.lint

import com.android.tools.lint.checks.infrastructure.TestFiles.kotlin
import com.android.tools.lint.checks.infrastructure.TestLintResult
import com.android.tools.lint.checks.infrastructure.TestLintTask.lint
import org.junit.Test

class HardcodedComposeTextDetectorTest {
    @Test
    fun `text in a composable call is reported`() {
        check("""Text("Save Room")""").expectErrorCount(1)
    }

    @Test
    fun `template with words is reported`() {
        check("""Text("Room ${'$'}name")""").expectErrorCount(1)
    }

    @Test
    fun `every branch that can be shown is reported`() {
        check("""Text(if (name == "admin") "Occupied" else "Vacant")""").expectErrorCount(2)
        check("""Text(when (name) { "a" -> "Paid"; else -> "Unpaid" })""").expectErrorCount(2)
        check("""Text(nullable ?: "Not available")""").expectErrorCount(1)
    }

    @Test
    fun `text passed as a format argument is reported`() {
        check("Text(stringResource(1, nullable ?: \"Not available\"))").expectErrorCount(1)
    }

    @Test
    fun `text in a toast is reported`() {
        check("android.widget.Toast.makeText(null, \"Room added\", 0)").expectErrorCount(1)
    }

    @Test
    fun `resources, values and symbols are allowed`() {
        check("Text(stringResource(1, name))").expectClean()
        check("Text(name)").expectClean()
        check("""Text("${'$'}name · 12/2026")""").expectClean()
    }

    @Test
    fun `keys and non-composable calls are allowed`() {
        check("""androidx.compose.runtime.key("room") { Text(name) }""").expectClean()
        check("""listOf("Occupied")""").expectClean()
    }

    @Test
    fun `previews are allowed`() {
        check("""Text("Sample")""", annotations = "@Preview @Composable").expectClean()
    }

    private fun check(body: String, annotations: String = "@Composable"): TestLintResult = lint()
        .files(
            kotlin(
                """
                package test
                import androidx.compose.material3.Text
                import androidx.compose.runtime.Composable
                import androidx.compose.ui.res.stringResource
                import androidx.compose.ui.tooling.preview.Preview

                $annotations
                fun Screen(name: String, nullable: String?) {
                    $body
                }
                """
            ).indented(),
            *composeStubs
        )
        .issues(HardcodedComposeTextDetector.ISSUE)
        .allowMissingSdk()
        .run()
}
