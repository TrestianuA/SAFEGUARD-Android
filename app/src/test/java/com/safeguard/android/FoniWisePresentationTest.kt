package com.safeguard.android

import androidx.compose.ui.graphics.Color
import org.junit.Assert.*
import org.junit.Test

class FoniWisePresentationTest {
    @Test fun languageActionAnnouncesDestinationNotCurrentAbbreviation() {
        assertEquals("Schimbă limba în engleză", foniWiseLanguageActionLabel(false))
        assertEquals("Switch language to Romanian", foniWiseLanguageActionLabel(true))
    }

    @Test fun secondaryFocusOnlyAppearsOnLowContrastSurfacesWithoutTouchOrClick() {
        assertTrue(foniWiseNeedsSecondaryFocus(true, true, false, false, false, Color.White))
        assertTrue(foniWiseNeedsSecondaryFocus(true, true, false, false, false, Color(0xFFE7F8DB)))
        assertTrue(foniWiseNeedsSecondaryFocus(true, true, false, false, false, Color.Transparent))
        assertFalse(foniWiseNeedsSecondaryFocus(true, true, false, false, false, Color(0xFF064D2B)))
        assertFalse(foniWiseNeedsSecondaryFocus(true, true, false, false, false, Color(0xFF087C26)))
        assertFalse(foniWiseNeedsSecondaryFocus(false, true, false, false, false, Color.White))
        assertFalse(foniWiseNeedsSecondaryFocus(true, false, false, false, false, Color.White))
        assertFalse(foniWiseNeedsSecondaryFocus(true, true, true, false, false, Color.White))
        assertFalse(foniWiseNeedsSecondaryFocus(true, true, false, true, false, Color.White))
        assertFalse(foniWiseNeedsSecondaryFocus(true, true, false, false, true, Color.White))
        assertEquals(4f, FoniWiseNeonWidth.value, 0f)
        assertEquals(2f, FoniWiseFocusWidth.value, 0f)
        assertEquals(150L, FONIWISE_NEON_HOLD_MS)
    }

    @Test fun languageChoiceOnlyAcceptsSupportedValues() {
        assertNull(validFoniWiseLanguage(null))
        assertNull(validFoniWiseLanguage(""))
        assertNull(validFoniWiseLanguage("fr"))
        assertEquals("ro", validFoniWiseLanguage("ro"))
        assertEquals("en", validFoniWiseLanguage("en"))
    }

    @Test fun romanianPatchDateAndUnknownValue() {
        assertEquals("05.02.2026", foniWisePatchDate("2026-02-05", false))
        assertEquals("2026-02-05", foniWisePatchDate("2026-02-05", true))
        assertEquals("unknown", foniWisePatchDate("unknown", false))
    }

    @Test fun notificationSingularAndPlural() {
        assertEquals("notificare", foniWiseNotificationLabel(1, false))
        assertEquals("notificări", foniWiseNotificationLabel(2, false))
        assertEquals("notification", foniWiseNotificationLabel(1, true))
        assertEquals("notifications", foniWiseNotificationLabel(0, true))
    }

    @Test fun displayLabelsHideOnlyLeadingTechnicalIdentifiers() {
        assertEquals("Setări obișnuite și dezvoltare", foniWiseDisplayLabel("V28 — Setări obișnuite și dezvoltare"))
        assertEquals("Appearance and identity · Domain", foniWiseDisplayLabel("V13 — Appearance and identity · Domain"))
        assertEquals("Wi-Fi 6", foniWiseDisplayLabel("Wi-Fi 6"))
        assertEquals("Example V28", foniWiseDisplayLabel("Example V28"))
    }

    @Test fun libraryPagesHaveIndependentKeys() {
        val root = foniWisePageKey(1, -1, -1, false)
        val category = foniWisePageKey(1, 0, -1, false)
        val lesson = foniWisePageKey(1, 0, 0, false)
        assertEquals(3, setOf(root, category, lesson).size)
        assertNotEquals(lesson, foniWisePageKey(1, 0, 0, true))
        assertEquals(foniWisePageKey(0, -1, -1, false), foniWisePageKey(0, 0, 0, false))
    }
    @Test fun secondaryPagesUseTheirExistingParent() {
        assertEquals(0, foniWiseParentTab(3))
        assertEquals(0, foniWiseParentTab(4))
        assertEquals(1, foniWiseParentTab(5))
        assertEquals(2, foniWiseParentTab(6))
        assertNull(foniWiseParentTab(0))
        assertNull(foniWiseParentTab(1))
        assertNull(foniWiseParentTab(2))
    }
    @Test fun scanNoticesDistinguishInterruptedLostAndFailedResults() {
        assertNull(foniWiseScanNotice("NONE", false, false))
        assertEquals(FoniWiseScanNotice.INTERRUPTED, foniWiseScanNotice("RUNNING", false, false))
        assertEquals(FoniWiseScanNotice.RESULT_LOST, foniWiseScanNotice("RESULT", false, false))
        assertEquals(FoniWiseScanNotice.UNAVAILABLE, foniWiseScanNotice("FAILED", false, false))
        assertNull(foniWiseScanNotice("unknown", false, false))
    }

    @Test fun scanNoticeNeverClaimsLossWhileScanOrReportExists() {
        FoniWiseScanPhase.values().forEach { phase ->
            assertNull(foniWiseScanNotice(phase.name, true, false))
            assertNull(foniWiseScanNotice(phase.name, false, true))
        }
    }

    @Test fun recommendationPagesHaveIndependentKeys() {
        val categories = RecommendationCategory.values().map { foniWisePageKey(2, 0, 0, false, it) }
        val root = foniWisePageKey(2, -1, -1, false)
        assertEquals(6, (categories + root).toSet().size)
        assertEquals(categories.first(), foniWisePageKey(2, -1, -1, false, RecommendationCategory.BATTERY))
        assertNotEquals(categories.first(), foniWisePageKey(2, 0, 0, true, RecommendationCategory.BATTERY))
    }

    @Test fun contextualReturnOnlyAppliesToExplicitDestinations() {
        val recommendations = FoniWiseReturnOrigin.RECOMMENDATIONS
        val autonomy = FoniWiseReturnOrigin.AUTONOMY
        assertEquals(recommendations, foniWiseContextualReturn(1, recommendations))
        assertEquals(recommendations, foniWiseContextualReturn(3, recommendations))
        assertEquals(autonomy, foniWiseContextualReturn(1, autonomy))
        assertNull(foniWiseContextualReturn(3, autonomy))
        assertNull(foniWiseContextualReturn(1, null))
        assertNull(foniWiseContextualReturn(0, recommendations))
    }

    @Test fun neonFeedbackKeepsConfirmedTapVisibleAndIgnoresDisabledControls() {
        assertEquals(150L, FONIWISE_NEON_HOLD_MS)
        assertFalse(foniWiseNeonHighlighted(true, false, false, false, false, false))
        assertTrue(foniWiseNeonHighlighted(true, false, false, false, true, false))
        assertTrue(foniWiseNeonHighlighted(true, false, false, false, false, true))
        assertTrue(foniWiseNeonHighlighted(true, true, false, false, false, false))
        assertTrue(foniWiseNeonHighlighted(true, false, true, false, false, false))
        assertTrue(foniWiseNeonHighlighted(true, false, false, true, false, false))
        assertFalse(foniWiseNeonHighlighted(false, true, true, true, true, true))
    }


    @Test fun recommendationDetailPagesHaveIndependentScrollKeys() {
        val category = RecommendationCategory.PERFORMANCE
        val root = foniWisePageKey(2, -1, -1, false)
        val index = foniWisePageKey(2, -1, -1, false, category)
        val guide = foniWisePageKey(2, -1, -1, false, category, recommendationGuideKey("phone-slow"))
        val result = foniWisePageKey(2, -1, -1, false, category, recommendationResultKey("space-info"))
        assertEquals(4, setOf(root, index, guide, result).size)
        assertNotEquals(guide, foniWisePageKey(2, -1, -1, true, category, recommendationGuideKey("phone-slow")))
        assertEquals(index, foniWisePageKey(2, -1, -1, false, category, null))
        assertEquals(root, foniWisePageKey(2, -1, -1, false, null, recommendationGuideKey("phone-slow")))
        assertEquals(foniWisePageKey(0, -1, -1, false), foniWisePageKey(0, -1, -1, false, category, recommendationGuideKey("phone-slow")))
    }
}
