package com.example.rentalapp.lint

import com.android.tools.lint.checks.infrastructure.TestFiles.kotlin
import com.android.tools.lint.checks.infrastructure.TestLintResult
import com.android.tools.lint.checks.infrastructure.TestLintTask.lint
import org.junit.Test

class HardcodedDesignValueDetectorTest {
    @Test
    fun `dimensions, text sizes and colors are reported`() {
        check("val a = 16.dp").expectErrorCount(1)
        check("val a = 1.5.dp").expectErrorCount(1)
        check("val a = 14.sp").expectErrorCount(1)
        check("val a = Color(0xFF2563EB)").expectErrorCount(1)
    }

    @Test
    fun `zero and computed values are allowed`() {
        check("val a = 0.dp").expectClean()
        check("fun size(count: Int) = count.dp").expectClean()
    }

    @Test
    fun `theme and previews are allowed`() {
        check("val a = 16.dp", packageName = "com.example.rentalapp.ui.theme").expectClean()
        check("@Preview fun Sample() { val a = 16.dp }").expectClean()
    }

    private fun check(
        body: String,
        packageName: String = "com.example.rentalapp.ui.landlord"
    ): TestLintResult = lint()
        .files(
            kotlin(
                """
                package $packageName
                import androidx.compose.ui.graphics.Color
                import androidx.compose.ui.tooling.preview.Preview
                import androidx.compose.ui.unit.dp
                import androidx.compose.ui.unit.sp

                $body
                """
            ).indented(),
            *composeStubs
        )
        .issues(HardcodedDesignValueDetector.ISSUE)
        .allowMissingSdk()
        .run()
}
