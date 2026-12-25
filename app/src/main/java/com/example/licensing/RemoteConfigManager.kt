package com.example.licensing

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class RemoteConfig(
  val whatsappNumberIntl: String = LicenseManager.WHATSAPP_NUMBER_INTL,
  val whatsappName: String = "OMAR",
  val currency: String = "USD",
  val trialDays: Int = DEFAULT_TRIAL_DAYS,
  val qrDownloadUrl: String = UpdateChecker.FALLBACK_APK_URL,
  val homeNotice: String = "",
  val homeNoticeUrl: String = "",
  val plansPromoMessage: String = "",
  val basicPrices: Map<LicenseDuration, String> = emptyMap(),
  val proPrices: Map<LicenseDuration, String> = emptyMap(),
  val lastUpdatedMs: Long = 0L,
) {
  companion object {
    const val DEFAULT_TRIAL_DAYS = 7
    const val MIN_TRIAL_DAYS = 1
    const val MAX_TRIAL_DAYS = 60
  }

  fun sanitizedWhatsappNumber(): String {
    val digits = whatsappNumberIntl.filter { it.isDigit() }
    return if (digits.length >= 7) digits else LicenseManager.WHATSAPP_NUMBER_INTL
  }

  fun safeNoticeUrlOrNull(): String? = safeHttpUrlOrNull(homeNoticeUrl)

  fun safeQrUrl(): String = safeHttpUrlOrNull(qrDownloadUrl) ?: UpdateChecker.FALLBACK_APK_URL

  fun priceFor(plan: LicensePlan, duration: LicenseDuration): String =
    when (plan) {
      LicensePlan.BASIC -> basicPrices[duration].orEmpty().trim()
      LicensePlan.PRO -> proPrices[duration].orEmpty().trim()
    }

  fun formattedPrice(plan: LicensePlan, duration: LicenseDuration): String? {
    val raw = priceFor(plan, duration)
    if (raw.isBlank()) return null
    val curr = currency.trim()
    return when {
      curr.isBlank() -> raw
      raw.contains(curr, ignoreCase = true) -> raw
      raw.startsWith("$") -> "$raw $curr"
      else -> "$$raw $curr"
    }
  }
}

sealed class RemoteConfigResult {
  data class Updated(val config: RemoteConfig) : RemoteConfigResult()
  data class Failed(val message: String, val cached: RemoteConfig) : RemoteConfigResult()
}

private fun safeHttpUrlOrNull(raw: String): String? {
  val trimmed = raw.trim()
  if (trimmed.isEmpty()) return null
  return if (
    trimmed.startsWith("https://", ignoreCase = true) ||
      trimmed.startsWith("http://", ignoreCase = true)
  ) {
    trimmed
  } else {
    null
  }
}

class RemoteConfigManager(context: Context) {

  private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  companion object {
    const val REMOTE_CONFIG_URL =
      "https://raw.githubusercontent.com/pecholatino/sue-o/main/config.json"

    private const val PREFS_NAME = "tuta_killa_remote_config_prefs"
    private const val KEY_CACHED_JSON = "cached_config_json"
    private const val KEY_LAST_UPDATED_MS = "last_updated_ms"

    fun parseConfigJson(rawJson: String, fetchedAtMs: Long = System.currentTimeMillis()): RemoteConfig? {
      return runCatching {
        val json = JSONObject(rawJson)
        val rawPhone = json.optString("whatsappNumero", LicenseManager.WHATSAPP_NUMBER_INTL)
        val cleanPhone =
          rawPhone.filter { it.isDigit() }.takeIf { it.length >= 7 }
            ?: LicenseManager.WHATSAPP_NUMBER_INTL
        val waName =
          json.optString("whatsappNombre", "OMAR").trim().ifBlank { "OMAR" }
        val currency =
          json.optString("moneda", "USD").trim().ifBlank { "USD" }
        val trialDays =
          json
            .optInt("diasPruebaGratis", RemoteConfig.DEFAULT_TRIAL_DAYS)
            .coerceIn(RemoteConfig.MIN_TRIAL_DAYS, RemoteConfig.MAX_TRIAL_DAYS)
        val qrUrl =
          safeHttpUrlOrNull(json.optString("qrDescargaUrl", ""))
            ?: UpdateChecker.FALLBACK_APK_URL
        val homeNotice = json.optString("avisoPortada", "").trim()
        val homeNoticeUrl = safeHttpUrlOrNull(json.optString("avisoUrl", "")).orEmpty()
        val plansPromo = json.optString("mensajePromoPlanes", "").trim()

        val pricesObj = json.optJSONObject("precios")
        val basicPrices = parsePlanPrices(pricesObj?.optJSONObject("basico"))
        val proPrices = parsePlanPrices(pricesObj?.optJSONObject("pro"))

        RemoteConfig(
          whatsappNumberIntl = cleanPhone,
          whatsappName = waName,
          currency = currency,
          trialDays = trialDays,
          qrDownloadUrl = qrUrl,
          homeNotice = homeNotice,
          homeNoticeUrl = homeNoticeUrl,
          plansPromoMessage = plansPromo,
          basicPrices = basicPrices,
          proPrices = proPrices,
          lastUpdatedMs = fetchedAtMs,
        )
      }.getOrNull()
    }

    private fun parsePlanPrices(obj: JSONObject?): Map<LicenseDuration, String> {
      if (obj == null) return emptyMap()
      val result = mutableMapOf<LicenseDuration, String>()
      val mapping =
        listOf(
          "30" to LicenseDuration.DAYS_30,
          "90" to LicenseDuration.DAYS_90,
          "365" to LicenseDuration.DAYS_365,
          "permanente" to LicenseDuration.LIFETIME,
        )
      for ((key, duration) in mapping) {
        val value = obj.optString(key, "").trim()
        if (value.isNotEmpty() && !value.equals("null", ignoreCase = true)) {
          result[duration] = value
        }
      }
      return result
    }
  }

  fun loadCached(): RemoteConfig {
    val cachedJson = prefs.getString(KEY_CACHED_JSON, null)
    val updatedMs = prefs.getLong(KEY_LAST_UPDATED_MS, 0L)
    if (cachedJson.isNullOrBlank()) return RemoteConfig()
    return parseConfigJson(cachedJson, updatedMs) ?: RemoteConfig()
  }

  suspend fun fetchAndCache(): RemoteConfigResult =
    withContext(Dispatchers.IO) {
      val cached = loadCached()
      runCatching {
        val urlWithBust = "$REMOTE_CONFIG_URL?ts=${System.currentTimeMillis()}"
        val conn =
          (URL(urlWithBust).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            requestMethod = "GET"
            setRequestProperty("Cache-Control", "no-cache")
            setRequestProperty("Pragma", "no-cache")
          }
        try {
          val code = conn.responseCode
          if (code !in 200..299) {
            return@withContext RemoteConfigResult.Failed(
              message = "No se pudieron descargar los parámetros ahora (código $code).",
              cached = cached,
            )
          }
          val text = conn.inputStream.bufferedReader().use { it.readText() }
          val now = System.currentTimeMillis()
          val parsed = parseConfigJson(text, fetchedAtMs = now)
          if (parsed == null) {
            return@withContext RemoteConfigResult.Failed(
              message = "El archivo remoto tiene un formato inválido. Se conservan los datos anteriores.",
              cached = cached,
            )
          }
          prefs
            .edit()
            .putString(KEY_CACHED_JSON, text)
            .putLong(KEY_LAST_UPDATED_MS, now)
            .apply()
          RemoteConfigResult.Updated(parsed)
        } finally {
          conn.disconnect()
        }
      }.getOrElse {
        RemoteConfigResult.Failed(
          message = "Sin conexión para actualizar parámetros. Se usan los últimos datos guardados.",
          cached = cached,
        )
      }
    }
}
