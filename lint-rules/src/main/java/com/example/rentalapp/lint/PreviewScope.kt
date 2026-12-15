package com.example.rentalapp.lint

import org.jetbrains.uast.UElement
import org.jetbrains.uast.UMethod
import org.jetbrains.uast.getParentOfType

/** Whether the element is inside a @Preview function, whose sample values never reach users. */
internal fun UElement.isInPreview(): Boolean =
    getParentOfType<UMethod>()?.uAnnotations.orEmpty().any {
        it.qualifiedName == "androidx.compose.ui.tooling.preview.Preview"
    }
