package com.notdefterim.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import java.util.regex.Pattern
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Ön derleme profilini üretir: uygulamayı açar, kilidi geçer ve takılmaların görüldüğü yerlerde
 * (Notlarım ↔ Parolalarım geçişi, not ekranı, klavye, sayfa okları, Ayarlar) gezer.
 *
 * Çalıştırma: ./gradlew :app:generateReleaseBaselineProfile
 * Emülatörde ekran kilidi PIN'i olmalı (uygulama girişte cihaz kilidini soruyor). PIN varsayılan 1111;
 * başkaysa: -Pandroid.testInstrumentationRunnerArguments.devicePin=<pin>
 * Metinler emülatör İngilizce ya da Türkçe olsun diye iki dilde aranır.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

  @get:Rule
  val rule = BaselineProfileRule()

  @Test
  fun generate() = rule.collect(
    packageName = PACKAGE_NAME,
    includeInStartupProfile = true
  ) {
    pressHome()
    startActivityAndWait()
    unlockApp()

    // Sekmeler arası geçiş: dokunarak ve kaydırarak
    repeat(2) {
      device.findObject(PASSWORDS_TAB)?.click()
      device.waitForIdle()
      device.findObject(NOTES_TAB)?.click()
      device.waitForIdle()
    }
    swipePages()
    // Kaydırmalardan sonra hangi sekmede kalındığı belli olmayabilir; Notlarım'a dön
    device.findObject(NOTES_TAB)?.click()
    device.waitForIdle()
    Thread.sleep(500)

    // Var olan bir notu aç ve sayfa oklarını kullan
    device.findObject(SAMPLE_NOTE)?.let { note ->
      note.click()
      device.waitForIdle()
      Thread.sleep(1_000)
      device.findObject(SCROLL_TO_BOTTOM)?.click()
      device.waitForIdle()
      device.findObject(SCROLL_TO_TOP)?.click()
      device.waitForIdle()
      device.pressBack()
      device.wait(Until.hasObject(NOTES_TAB), 5_000)
    }

    // Yeni not: içerik alanına dokunup klavyeyi aç, sonra hiçbir şey yazmadan çık (boş not kaydedilmez)
    device.findObject(NEW_NOTE)?.let { fab ->
      fab.click()
      device.wait(Until.hasObject(NOTE_PLACEHOLDER), 5_000)
      device.findObject(NOTE_PLACEHOLDER)?.click()
      device.waitForIdle()
      Thread.sleep(800) // klavye animasyonu
      device.pressBack() // klavyeyi kapat
      device.waitForIdle()
      device.pressBack() // nottan çık
      device.wait(Until.hasObject(NOTES_TAB), 5_000)
    }

    // Ayarlar
    device.findObject(SETTINGS)?.let { settings ->
      settings.click()
      device.waitForIdle()
      device.pressBack()
      device.wait(Until.hasObject(NOTES_TAB), 5_000)
    }
  }

  /** Uygulama girişte cihaz kilidini soruyor: düğmeye dokunup emülatörün PIN'ini yazar. */
  private fun MacrobenchmarkScope.unlockApp() {
    if (device.wait(Until.hasObject(NOTES_TAB), 2_000)) return
    device.wait(Until.hasObject(UNLOCK_BUTTON), 5_000)
    device.findObject(UNLOCK_BUTTON)?.click()
    device.waitForIdle()
    Thread.sleep(1_000) // sistemin PIN ekranı
    val pin = InstrumentationRegistry.getArguments().getString("devicePin") ?: "1111"
    device.executeShellCommand("input text $pin")
    device.executeShellCommand("input keyevent 66")
    check(device.wait(Until.hasObject(NOTES_TAB), 10_000)) {
      "Uygulamanın kilidi açılamadı; emülatörün ekran kilidi PIN'i doğru mu?"
    }
  }

  private fun MacrobenchmarkScope.swipePages() {
    val width = device.displayWidth
    val height = device.displayHeight
    repeat(2) {
      device.swipe(width * 3 / 4, height / 2, width / 4, height / 2, 20)
      device.waitForIdle()
    }
  }

  private companion object {
    const val PACKAGE_NAME = "io.github.meteaydo.notdefterim"

    val NOTES_TAB = By.text(Pattern.compile("My Notes|Notlarım"))
    val PASSWORDS_TAB = By.text(Pattern.compile("My Passwords|Parolalarım"))
    val UNLOCK_BUTTON = By.desc(Pattern.compile("Tap to unlock|Açmak için dokun"))
    // Yalnız örnek notlar ("(Sample) Email" gibi örnek parolalar değil)
    val SAMPLE_NOTE = By.text(
      Pattern.compile(
        "\\((Sample|Örnek)\\) (Shopping List|Weekend Plan|New Project Ideas|" +
          "Market İhtiyaçları|Hafta Sonu Planı|Yeni Proje Fikirleri)"
      )
    )
    val SCROLL_TO_BOTTOM = By.desc(Pattern.compile("Scroll to bottom|Sayfa sonuna git"))
    val SCROLL_TO_TOP = By.desc(Pattern.compile("Scroll to top|Sayfa başına git"))
    val NEW_NOTE = By.desc(Pattern.compile("New Note|Yeni Not"))
    val NOTE_PLACEHOLDER = By.text(Pattern.compile("Write your note\\.\\.\\.|Notunuzu yazın\\.\\.\\."))
    val SETTINGS = By.desc(Pattern.compile("Settings|Ayarlar"))
  }
}

