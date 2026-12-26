package com.example.rentalapp.lint

import com.android.tools.lint.client.api.UElementHandler
import com.android.tools.lint.detector.api.Category
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.Implementation
import com.android.tools.lint.detector.api.Issue
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.Scope
import com.android.tools.lint.detector.api.Severity
import com.android.tools.lint.detector.api.SourceCodeScanner
import com.intellij.psi.PsiMethod
import com.intellij.psi.PsiParameter
import org.jetbrains.uast.UBlockExpression
import org.jetbrains.uast.UCallExpression
import org.jetbrains.uast.UDeclarationsExpression
import org.jetbrains.uast.UElement
import org.jetbrains.uast.UExpression
import org.jetbrains.uast.UExpressionList
import org.jetbrains.uast.UIfExpression
import org.jetbrains.uast.ULiteralExpression
import org.jetbrains.uast.UParenthesizedExpression
import org.jetbrains.uast.UPolyadicExpression
import org.jetbrains.uast.USwitchClauseExpressionWithBody
import org.jetbrains.uast.USwitchExpression
import org.jetbrains.uast.UVariable
import org.jetbrains.uast.UYieldExpression
import org.jetbrains.uast.UastBinaryOperator

/**
 * Reports text written directly in a composable call or a toast. The built-in HardcodedText check
 * only reads XML layouts.
 */
class HardcodedComposeTextDetector :
    Detector(),
    SourceCodeScanner {
    override fun getApplicableUastTypes(): List<Class<out UElement>> =
        listOf(UCallExpression::class.java)

    override fun createUastHandler(context: JavaContext) = object : UElementHandler() {
        @Suppress("ReturnCount")
        override fun visitCallExpression(node: UCallExpression) {
            val source = node.sourcePsi?.text.orEmpty()
            if (
                (source.contains("Toast.") || source.contains("makeText")) &&
                source.contains("\"")
            ) {
                context.report(ISSUE, node, context.getLocation(node), MESSAGE)
                return
            }
            val method = node.resolve()
            if (method == null) {
                if (node.methodName == "makeText") {
                    node.valueArguments
                        .flatMap(::literalTexts)
                        .filter { it.hasLetters() }
                        .forEach { context.report(ISSUE, it, context.getLocation(it), MESSAGE) }
                }
                return
            }
            if (!showsText(context, method) || node.isInPreview()) return
            context.evaluator.computeArgumentMapping(node, method)
                .filterValues { method.name in RESOURCE_FUNCTIONS || it.isText() }
                .keys
                .flatMap(::literalTexts)
                .forEach { context.report(ISSUE, it, context.getLocation(it), MESSAGE) }
        }
    }

    private fun showsText(context: JavaContext, method: PsiMethod): Boolean {
        val packageName = context.evaluator.getPackage(method)?.qualifiedName.orEmpty()
        return when {
            // Their strings are keys and debugging labels, not UI text.
            NON_UI_PACKAGES.any(packageName::startsWith) -> false

            method.containingClass?.qualifiedName == TOAST -> true

            else -> method.hasAnnotation(COMPOSABLE)
        }
    }

    private fun PsiParameter.isText(): Boolean = type.canonicalText in TEXT_TYPES

    /** The literals that can become the value of [expression], without those in its conditions. */
    private fun literalTexts(expression: UExpression?): List<UExpression> = when (expression) {
        is ULiteralExpression -> listOf(expression).filter { it.hasLetters() }

        is UPolyadicExpression -> listOf(expression).filter { text ->
            text.operator == UastBinaryOperator.PLUS && text.operands.any { it.hasLetters() }
        }

        is UParenthesizedExpression -> literalTexts(expression.expression)

        is UIfExpression ->
            literalTexts(expression.thenExpression) + literalTexts(expression.elseExpression)

        is USwitchExpression ->
            expression.body.expressions
                .filterIsInstance<USwitchClauseExpressionWithBody>()
                .flatMap { literalTexts(it.body.expressions.lastOrNull()) }

        is UBlockExpression -> literalTexts(expression.expressions.lastOrNull())

        is UYieldExpression -> literalTexts(expression.expression)

        // Kotlin's `a ?: b` is a list: a temporary variable for a, then an if.
        is UExpressionList -> expression.expressions.flatMap(::literalTexts)

        is UDeclarationsExpression ->
            expression.declarations
                .filterIsInstance<UVariable>()
                .flatMap { literalTexts(it.uastInitializer) }

        else -> emptyList()
    }

    private fun UExpression.hasLetters(): Boolean =
        ((this as? ULiteralExpression)?.value as? String).orEmpty().any(Char::isLetter)

    companion object {
        private const val MESSAGE =
            "Hard-coded text: move it to `strings.xml` and use `stringResource`"
        private const val COMPOSABLE = "androidx.compose.runtime.Composable"
        private const val TOAST = "android.widget.Toast"
        private val NON_UI_PACKAGES =
            listOf("androidx.compose.animation", "androidx.compose.runtime")
        private val RESOURCE_FUNCTIONS = setOf("stringResource", "pluralStringResource")
        private val TEXT_TYPES = setOf("java.lang.String", "java.lang.CharSequence")

        val ISSUE = Issue.create(
            id = "HardcodedComposeText",
            briefDescription = "Hard-coded text in Compose",
            explanation = """
                All UI text belongs in `res/values/strings.xml`, so that wording stays consistent \
                and can be translated. Text in `@Preview` functions is allowed.
                """,
            category = Category.I18N,
            severity = Severity.ERROR,
            implementation =
                Implementation(HardcodedComposeTextDetector::class.java, Scope.JAVA_FILE_SCOPE)
        )
    }
}
