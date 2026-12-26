package com.example.rentalapp.lint

import com.android.tools.lint.detector.api.Category
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.Implementation
import com.android.tools.lint.detector.api.Issue
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.Scope
import com.android.tools.lint.detector.api.Severity
import com.android.tools.lint.detector.api.SourceCodeScanner
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiMember
import com.intellij.psi.PsiMethod
import org.jetbrains.uast.UCallExpression
import org.jetbrains.uast.UElement
import org.jetbrains.uast.UExpression
import org.jetbrains.uast.UQualifiedReferenceExpression
import org.jetbrains.uast.UReferenceExpression

/** Reports `16.dp`, `14.sp` and `Color(0xFF…)` outside the theme package. Zero is allowed. */
class HardcodedDesignValueDetector :
    Detector(),
    SourceCodeScanner {
    override fun getApplicableReferenceNames(): List<String> = listOf("dp", "sp")

    override fun visitReference(
        context: JavaContext,
        reference: UReferenceExpression,
        referenced: PsiElement
    ) {
        val value = (reference.uastParent as? UQualifiedReferenceExpression)?.receiver
        val number = value?.evaluate() as? Number
        val isUnit = (referenced as? PsiMember)?.containingClass?.qualifiedName in UNITS
        if (isUnit && number != null && number.toDouble() != 0.0) {
            report(context, reference.uastParent ?: reference)
        }
    }

    override fun getApplicableMethodNames(): List<String> = listOf("Color")

    override fun visitMethodCall(context: JavaContext, node: UCallExpression, method: PsiMethod) {
        val isColor = method.containingClass?.qualifiedName == COLORS
        if (isColor && node.valueArguments.any(UExpression::isNumber)) report(context, node)
    }

    private fun report(context: JavaContext, element: UElement) {
        val inTheme = context.uastFile?.packageName == THEME_PACKAGE
        if (!inTheme && !element.isInPreview()) {
            context.report(ISSUE, element, context.getLocation(element), MESSAGE)
        }
    }

    companion object {
        private const val MESSAGE =
            "Hard-coded design value: use a token from `ui/theme`, or add one there"
        private val UNITS =
            setOf("androidx.compose.ui.unit.DpKt", "androidx.compose.ui.unit.TextUnitKt")
        private const val COLORS = "androidx.compose.ui.graphics.ColorKt"
        private const val THEME_PACKAGE = "com.example.rentalapp.ui.theme"

        val ISSUE = Issue.create(
            id = "HardcodedDesignValue",
            briefDescription = "Hard-coded dimension or color",
            explanation = """
                Dimensions, text sizes and colors belong in `ui/theme`, so that screens stay \
                consistent. Values in `@Preview` functions are allowed.
                """,
            category = Category.CORRECTNESS,
            severity = Severity.ERROR,
            implementation =
                Implementation(HardcodedDesignValueDetector::class.java, Scope.JAVA_FILE_SCOPE)
        )
    }
}

private fun UExpression.isNumber(): Boolean = evaluate() is Number
