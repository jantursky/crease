package com.jantursky.crease

import androidx.compose.ui.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class FoldEqualityTest {
    private fun fold(
        bounds: Rect = Rect(0f, 0f, 10f, 100f),
        orientation: FoldOrientation = FoldOrientation.Vertical,
        isSeparating: Boolean = true,
        isOccluding: Boolean = false,
    ) = Fold(bounds, orientation, isSeparating, isOccluding)

    @Test
    fun foldsWithEqualFieldsAreEqual() {
        assertEquals(fold(), fold())
        assertEquals(fold().hashCode(), fold().hashCode())
    }

    @Test
    fun aChangeOfAnyFieldMakesFoldsUnequal() {
        assertNotEquals(fold(), fold(bounds = Rect(1f, 0f, 10f, 100f)))
        assertNotEquals(fold(), fold(orientation = FoldOrientation.Horizontal))
        assertNotEquals(fold(), fold(isSeparating = false))
        assertNotEquals(fold(), fold(isOccluding = true))
    }
}
