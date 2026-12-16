package com.nuvio.app.features.player

import com.nuvio.app.text.resource

import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.lang_chinese_traditional
import nuvio.composeapp.generated.resources.lang_english
import nuvio.composeapp.generated.resources.lang_malayalam
import nuvio.composeapp.generated.resources.lang_portuguese_brazil
import nuvio.composeapp.generated.resources.lang_spanish_latin_america
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlayerLanguagePreferencesTest {

    @Test
    fun everyLanguageOptionResolvesToItsOwnLabel() {
        AvailableLanguageOptions.forEach { option ->
            assertEquals(option.labelRes, languageLabelResForCode(option.code), option.code)
        }
    }

    @Test
    fun resolvesLabelsForAliasesNamesAndRegionalVariants() {
        assertEquals(Res.string.lang_english, languageLabelResForCode("eng")?.resource)
        assertEquals(Res.string.lang_english, languageLabelResForCode("English [Forced]")?.resource)
        assertEquals(Res.string.lang_portuguese_brazil, languageLabelResForCode("pob")?.resource)
        assertEquals(Res.string.lang_portuguese_brazil, languageLabelResForCode("Brazilian Portuguese")?.resource)
        assertEquals(Res.string.lang_chinese_traditional, languageLabelResForCode("zh_TW")?.resource)
        assertEquals(Res.string.lang_spanish_latin_america, languageLabelResForCode("Spanish (Latin America)")?.resource)
        assertEquals(Res.string.lang_malayalam, languageLabelResForCode("Malayalam")?.resource)
        assertEquals(Res.string.lang_malayalam, languageLabelResForCode("Malayalam SDH")?.resource)
        assertEquals(Res.string.lang_english, languageLabelResForCode("English  \t SDH")?.resource)
    }

    @Test
    fun returnsNoLabelForMissingOrUnknownCodes() {
        assertNull(languageLabelResForCode(null))
        assertNull(languageLabelResForCode(" "))
        assertNull(languageLabelResForCode("xx"))
    }

    @Test
    fun prefersTheLongestLanguageNameInATrackTitle() {
        assertEquals("vi", normalizeLanguageCode("Lao Vietnamese"))
        assertEquals("vi", normalizeLanguageCode("Vietnamese Lao"))
    }

    @Test
    fun breaksTiesBetweenEqualLengthNamesByDeclarationOrder() {
        assertEquals("nl", normalizeLanguageCode("Hindi Dutch"))
        assertEquals("nl", normalizeLanguageCode("Dutch Hindi"))
    }
}
