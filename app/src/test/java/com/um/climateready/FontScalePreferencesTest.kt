package com.um.climateready

import com.um.climateready.core.util.FontScalePreferences
import org.junit.Assert.assertEquals
import org.junit.Test

class FontScalePreferencesTest {

    @Test
    fun resolveFontScale_returnsTextOnlyScalesAndPreservesSystemDefault() {
        assertEquals(1.0f, FontScalePreferences.resolveFontScale(FontScalePreferences.MODE_NORMAL, 1.3f), 0.001f)
        assertEquals(1.2f, FontScalePreferences.resolveFontScale(FontScalePreferences.MODE_LARGE, 1.0f), 0.001f)
        assertEquals(1.4f, FontScalePreferences.resolveFontScale(FontScalePreferences.MODE_EXTRA_LARGE, 1.0f), 0.001f)
        assertEquals(1.35f, FontScalePreferences.resolveFontScale(FontScalePreferences.MODE_SYSTEM, 1.35f), 0.001f)
        assertEquals(1.15f, FontScalePreferences.resolveFontScale("unknown", 1.15f), 0.001f)
    }
}
