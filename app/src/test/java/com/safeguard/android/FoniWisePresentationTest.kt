package com.safeguard.android

import org.junit.Assert.*
import org.junit.Test

class FoniWisePresentationTest {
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
}
