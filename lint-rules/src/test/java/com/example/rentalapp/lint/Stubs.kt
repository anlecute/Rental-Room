package com.example.rentalapp.lint

import com.android.tools.lint.checks.infrastructure.TestFiles.kotlin

internal val composeStubs = arrayOf(
    kotlin(
        """
        package androidx.compose.runtime
        annotation class Composable
        @Composable fun <T> key(name: String, block: @Composable () -> T): T = block()
        """
    ).indented(),
    kotlin(
        """
        package androidx.compose.ui.tooling.preview
        annotation class Preview
        """
    ).indented(),
    kotlin(
        """
        package androidx.compose.ui.res
        import androidx.compose.runtime.Composable
        @Composable fun stringResource(id: Int, vararg formatArgs: Any): String = ""
        """
    ).indented(),
    kotlin(
        """
        package androidx.compose.material3
        import androidx.compose.runtime.Composable
        @Composable fun Text(text: String) {}
        """
    ).indented(),
    kotlin(
        "src/androidx/compose/ui/unit/Dp.kt",
        """
        package androidx.compose.ui.unit
        class Dp(val value: Float)
        val Int.dp: Dp get() = Dp(this.toFloat())
        val Double.dp: Dp get() = Dp(this.toFloat())
        """
    ).indented(),
    kotlin(
        "src/androidx/compose/ui/unit/TextUnit.kt",
        """
        package androidx.compose.ui.unit
        class TextUnit(val value: Float)
        val Int.sp: TextUnit get() = TextUnit(this.toFloat())
        """
    ).indented(),
    kotlin(
        "src/androidx/compose/ui/graphics/Color.kt",
        """
        package androidx.compose.ui.graphics
        class Color
        fun Color(color: Long): Color = Color()
        """
    ).indented()
)
