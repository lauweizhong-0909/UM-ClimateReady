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

        assertEquals(0, FontScalePreferences.modeToSliderIndex(FontScalePreferences.MODE_SYSTEM))
        assertEquals(1, FontScalePreferences.modeToSliderIndex(FontScalePreferences.MODE_NORMAL))
        assertEquals(2, FontScalePreferences.modeToSliderIndex(FontScalePreferences.MODE_LARGE))
        assertEquals(3, FontScalePreferences.modeToSliderIndex(FontScalePreferences.MODE_EXTRA_LARGE))
        assertEquals(FontScalePreferences.MODE_SYSTEM, FontScalePreferences.sliderIndexToMode(0))
        assertEquals(FontScalePreferences.MODE_NORMAL, FontScalePreferences.sliderIndexToMode(1))
        assertEquals(FontScalePreferences.MODE_LARGE, FontScalePreferences.sliderIndexToMode(2))
        assertEquals(FontScalePreferences.MODE_EXTRA_LARGE, FontScalePreferences.sliderIndexToMode(3))
    }
}
