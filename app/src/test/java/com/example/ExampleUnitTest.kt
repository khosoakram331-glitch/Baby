package com.example

import com.example.core.LanguageDetector
import com.example.core.OfflineFriendBrain
import com.example.core.SafeMathEvaluator
import com.example.data.db.AppThemeMode
import com.example.data.db.AssistantLanguage
import com.example.data.db.BabyAiPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun safeMathEvaluator_computesArithmeticAndRomanUrduOperators() {
    assertEquals(6000.0, SafeMathEvaluator.evaluate("125 * 48") ?: Double.NaN, 0.0001)
    assertEquals(40.0, SafeMathEvaluator.evaluate("25 jama 15") ?: Double.NaN, 0.0001)
    assertEquals(60.0, SafeMathEvaluator.evaluate("hisab 12 * 5 karo") ?: Double.NaN, 0.0001)
    assertEquals("6000", SafeMathEvaluator.format(6000.0))
    assertNull(SafeMathEvaluator.evaluate("10 / 0"))
    assertNull(SafeMathEvaluator.evaluate("explain quantum physics"))
  }

  @Test
  fun unitConversion_convertsKmToMiles() {
    val result = OfflineFriendBrain.matchUnitConversion("10 km to miles")
    assertNotNull(result)
    assertTrue("Expected miles output, got: $result", result!!.contains("6.214 mi"))
  }

  @Test
  fun languageDetector_detectsUrduRomanUrduAndEnglish() {
    assertEquals("ur", LanguageDetector.detect("السلام علیکم", AssistantLanguage.AUTO))
    assertEquals("roman_ur", LanguageDetector.detect("kya haal hai dost", AssistantLanguage.AUTO))
    assertEquals("en", LanguageDetector.detect("hello friend how are you", AssistantLanguage.AUTO))
    assertEquals("ur", LanguageDetector.detect("hello", AssistantLanguage.URDU))
    assertTrue(LanguageDetector.isRtl("ur", "السلام علیکم"))
  }

  @Test
  fun preferences_defaultToRehmanAndParseThemeModes() {
    val defaults = BabyAiPreferences()
    assertEquals("Rehman", defaults.userName)
    assertEquals(AppThemeMode.DARK, defaults.themeMode)
    assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromCode("light"))
    assertEquals(AppThemeMode.DARK, AppThemeMode.fromCode("dark"))
    assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromCode("system"))
    assertEquals(AppThemeMode.DARK, AppThemeMode.fromCode("unknown"))
  }
}
