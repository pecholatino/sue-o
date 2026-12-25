package com.example.data

import android.content.Context
import android.net.Uri
import com.example.model.SessionType
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AudioRepository(private val context: Context) {

  private val baseDir: File by lazy {
    File(context.filesDir, "tuta_killa_audio").apply { mkdirs() }
  }

  private fun voiceWavFile(session: SessionType, dayIndex: Int): File =
    File(baseDir, "voz_${session.key}_$dayIndex.wav")

  private fun legacyVoiceM4aFile(session: SessionType, dayIndex: Int): File =
    File(baseDir, "voz_${session.key}_$dayIndex.m4a")

  fun voiceFile(session: SessionType, dayIndex: Int): File {
    val wav = voiceWavFile(session, dayIndex)
    if (wav.exists() && wav.length() > 0L) return wav
    val legacy = legacyVoiceM4aFile(session, dayIndex)
    if (legacy.exists() && legacy.length() > 0L) return legacy
    return wav
  }

  fun tempVoiceFile(): File = File(baseDir, "temp_recording.wav")

  fun musicFile(session: SessionType, dayIndex: Int): File =
    File(baseDir, "musica_${session.key}_$dayIndex.audio")

  fun hasVoice(session: SessionType, dayIndex: Int): Boolean {
    val file = voiceFile(session, dayIndex)
    return file.exists() && file.length() > 0L
  }

  fun hasMusic(session: SessionType, dayIndex: Int): Boolean {
    val file = musicFile(session, dayIndex)
    return file.exists() && file.length() > 0L
  }

  fun getVoiceStatusForWeek(session: SessionType): List<Boolean> =
    (0..6).map { hasVoice(session, it) }

  fun getMusicStatusForWeek(session: SessionType): List<Boolean> =
    (0..6).map { hasMusic(session, it) }

  fun availableMusicFile(session: SessionType, preferredDay: Int): File? {
    val todayFile = musicFile(session, preferredDay)
    if (todayFile.exists() && todayFile.length() > 0L) return todayFile
    for (i in 0..6) {
      val candidate = musicFile(session, i)
      if (candidate.exists() && candidate.length() > 0L) return candidate
    }
    return null
  }

  fun commitTempRecording(session: SessionType, dayIndex: Int): Result<File> = runCatching {
    val temp = tempVoiceFile()
    require(temp.exists() && temp.length() > 44L) {
      "No se capturó audio suficiente. Intenta hablar un poco más cerca del micrófono."
    }
    val dest = voiceWavFile(session, dayIndex)
    if (dest.exists()) dest.delete()
    legacyVoiceM4aFile(session, dayIndex).let { if (it.exists()) it.delete() }
    if (!temp.renameTo(dest)) {
      temp.copyTo(dest, overwrite = true)
      temp.delete()
    }
    dest
  }

  fun discardTempRecording() {
    runCatching {
      val temp = tempVoiceFile()
      if (temp.exists()) temp.delete()
    }
  }

  suspend fun importAudioFromUri(
    session: SessionType,
    dayIndex: Int,
    isVoice: Boolean,
    uri: Uri,
  ): Result<File> =
    withContext(Dispatchers.IO) {
      runCatching {
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
        val isWav = mime.contains("wav", ignoreCase = true) || uri.toString().endsWith(".wav", ignoreCase = true)
        val dest =
          when {
            isVoice && isWav -> voiceWavFile(session, dayIndex)
            isVoice -> legacyVoiceM4aFile(session, dayIndex)
            else -> musicFile(session, dayIndex)
          }
        val temp = File(baseDir, "import_temp_${System.currentTimeMillis()}")
        context.contentResolver.openInputStream(uri)?.use { input ->
          FileOutputStream(temp).use { output ->
            input.copyTo(output)
          }
        } ?: throw IllegalStateException("No se pudo abrir el archivo seleccionado.")
        if (temp.length() <= 0L) {
          temp.delete()
          throw IllegalStateException("El archivo de audio está vacío.")
        }
        if (dest.exists()) dest.delete()
        if (isVoice) {
          val other = if (isWav) legacyVoiceM4aFile(session, dayIndex) else voiceWavFile(session, dayIndex)
          if (other.exists()) other.delete()
        }
        if (!temp.renameTo(dest)) {
          temp.copyTo(dest, overwrite = true)
          temp.delete()
        }
        dest
      }
    }

  fun deleteVoice(session: SessionType, dayIndex: Int) {
    runCatching {
      voiceWavFile(session, dayIndex).let { if (it.exists()) it.delete() }
      legacyVoiceM4aFile(session, dayIndex).let { if (it.exists()) it.delete() }
    }
  }

  fun deleteMusic(session: SessionType, dayIndex: Int) {
    runCatching {
      val file = musicFile(session, dayIndex)
      if (file.exists()) file.delete()
    }
  }

  fun optionalWelcomeFile(session: SessionType): File? {
    val candidates =
      listOf(
        File(baseDir, "bienvenida_${session.key}.wav"),
        File(baseDir, "bienvenida_${session.key}.m4a"),
        File(baseDir, "bienvenida.wav"),
        File(baseDir, "bienvenida.m4a"),
      )
    return candidates.firstOrNull { it.exists() && it.length() > 0L }
  }

  fun optionalClosingFile(session: SessionType): File? {
    val candidates =
      listOf(
        File(baseDir, "cierre_${session.key}.wav"),
        File(baseDir, "cierre_${session.key}.m4a"),
        File(baseDir, "cierre.wav"),
        File(baseDir, "cierre.m4a"),
      )
    return candidates.firstOrNull { it.exists() && it.length() > 0L }
  }
}
