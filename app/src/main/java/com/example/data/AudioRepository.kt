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

  fun voiceFile(session: SessionType, dayIndex: Int): File =
    File(baseDir, "voz_${session.key}_$dayIndex.m4a")

  fun tempVoiceFile(): File = File(baseDir, "temp_recording.m4a")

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
    require(temp.exists() && temp.length() > 0L) {
      "No se capturó audio suficiente. Intenta hablar un poco más cerca del micrófono."
    }
    val dest = voiceFile(session, dayIndex)
    if (dest.exists()) dest.delete()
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
        val dest = if (isVoice) voiceFile(session, dayIndex) else musicFile(session, dayIndex)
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
        if (!temp.renameTo(dest)) {
          temp.copyTo(dest, overwrite = true)
          temp.delete()
        }
        dest
      }
    }

  fun deleteVoice(session: SessionType, dayIndex: Int) {
    runCatching {
      val file = voiceFile(session, dayIndex)
      if (file.exists()) file.delete()
    }
  }

  fun deleteMusic(session: SessionType, dayIndex: Int) {
    runCatching {
      val file = musicFile(session, dayIndex)
      if (file.exists()) file.delete()
    }
  }
}
