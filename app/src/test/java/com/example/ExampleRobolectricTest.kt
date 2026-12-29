package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.GgufModelManager
import com.example.core.LocalOfflineBrain
import com.example.core.PhoneActionController
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  private fun createBrain(context: Context): LocalOfflineBrain =
    LocalOfflineBrain(
      phoneActions = PhoneActionController(context),
      modelManager = GgufModelManager(context)
    )

  @Test
  fun appMetadata_matchesBabyAiReleaseIdentity() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("Baby AI", context.getString(R.string.app_name))
    assertEquals("com.rehman.babyai", context.packageName)
  }

  @Test
  fun creatorQueries_returnExactRehmanAttribution() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val brain = createBrain(context)
    val queries = listOf(
      "Who created you?" to "en",
      "Tumhein kisne banaya?" to "roman_ur",
      "تمہیں کس نے بنایا؟" to "ur"
    )
    for ((query, lang) in queries) {
      val reply = brain.respond(
        userText = query,
        languageCode = lang,
        history = emptyList(),
        rememberedUserName = "Rehman",
        activeGgufName = "",
        activeGgufPath = "",
        isInternetConnected = false
      )
      assertEquals("Failed for query: $query", "Mujhe Rehman ne banaya hai.", reply.text)
    }
  }

  @Test
  fun rememberedNameQuery_returnsRehman() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val brain = createBrain(context)
    val reply = brain.respond(
      userText = "what is my name",
      languageCode = "en",
      history = emptyList(),
      rememberedUserName = "Rehman",
      activeGgufName = "",
      activeGgufPath = "",
      isInternetConnected = false
    )
    assertTrue("Expected reply to contain Rehman: ${reply.text}", reply.text.contains("Rehman"))
  }

  @Test
  fun offlineStudioPrompts_triggerPhotoAndVideoActions() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val brain = createBrain(context)
    val photoReply = brain.respond(
      userText = "photo banao golden sunset",
      languageCode = "roman_ur",
      history = emptyList(),
      rememberedUserName = "Rehman",
      activeGgufName = "",
      activeGgufPath = "",
      isInternetConnected = false
    )
    val videoReply = brain.respond(
      userText = "video banao neon city",
      languageCode = "roman_ur",
      history = emptyList(),
      rememberedUserName = "Rehman",
      activeGgufName = "",
      activeGgufPath = "",
      isInternetConnected = false
    )
    assertNotNull(photoReply.studioPhotoPrompt)
    assertNotNull(videoReply.studioVideoPrompt)
  }
}
