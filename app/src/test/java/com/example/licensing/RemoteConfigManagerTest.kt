package com.example.licensing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RemoteConfigManagerTest {

  @Test
  fun parseConfigJsonReadsAllFieldsAndSanitizesPhone() {
    val json = """
      {
        "whatsappNumero": "+593 98-765-4321",
        "whatsappNombre": "Soporte",
        "moneda": "USD",
        "diasPruebaGratis": 10,
        "qrDescargaUrl": "https://example.com/tuta.apk",
        "avisoPortada": "Promo especial",
        "avisoUrl": "https://example.com/promo",
        "mensajePromoPlanes": "20% de descuento",
        "precios": {
          "basico": {
            "30": "2.99",
            "90": "7.99",
            "365": "24.99",
            "permanente": "49.99"
          },
          "pro": {
            "30": "4.99",
            "90": "$12.99",
            "365": "39.99 USD",
            "permanente": ""
          }
        }
      }
    """.trimIndent()

    val cfg = RemoteConfigManager.parseConfigJson(json, fetchedAtMs = 1234L)
    assertNotNull(cfg)
    cfg!!
    assertEquals("593987654321", cfg.sanitizedWhatsappNumber())
    assertEquals("Soporte", cfg.whatsappName)
    assertEquals(10, cfg.trialDays)
    assertEquals("https://example.com/tuta.apk", cfg.safeQrUrl())
    assertEquals("Promo especial", cfg.homeNotice)
    assertEquals("https://example.com/promo", cfg.safeNoticeUrlOrNull())
    assertEquals("20% de descuento", cfg.plansPromoMessage)
    assertEquals("$2.99 USD", cfg.formattedPrice(LicensePlan.BASIC, LicenseDuration.DAYS_30))
    assertEquals("$12.99 USD", cfg.formattedPrice(LicensePlan.PRO, LicenseDuration.DAYS_90))
    assertEquals("39.99 USD", cfg.formattedPrice(LicensePlan.PRO, LicenseDuration.DAYS_365))
    assertNull(cfg.formattedPrice(LicensePlan.PRO, LicenseDuration.LIFETIME))
  }

  @Test
  fun parseConfigJsonRejectsUnsafeUrlsAndClampsTrialDays() {
    val json = """
      {
        "whatsappNumero": "123",
        "diasPruebaGratis": 999,
        "qrDescargaUrl": "javascript:alert(1)",
        "avisoUrl": "file:///etc/passwd"
      }
    """.trimIndent()

    val cfg = RemoteConfigManager.parseConfigJson(json)
    assertNotNull(cfg)
    cfg!!
    assertEquals(LicenseManager.WHATSAPP_NUMBER_INTL, cfg.sanitizedWhatsappNumber())
    assertEquals(RemoteConfig.MAX_TRIAL_DAYS, cfg.trialDays)
    assertEquals(UpdateChecker.FALLBACK_APK_URL, cfg.safeQrUrl())
    assertNull(cfg.safeNoticeUrlOrNull())
  }

  @Test
  fun parseConfigJsonReturnsNullForMalformedJson() {
    assertNull(RemoteConfigManager.parseConfigJson("{bad json"))
  }
}
