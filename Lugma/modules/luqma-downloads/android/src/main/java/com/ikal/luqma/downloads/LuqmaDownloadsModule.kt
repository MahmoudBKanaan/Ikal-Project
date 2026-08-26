package com.ikal.luqma.downloads

import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import expo.modules.kotlin.exception.CodedException
import expo.modules.kotlin.exception.Exceptions
import expo.modules.kotlin.functions.Coroutine
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import java.io.File
import java.io.FileOutputStream

class LuqmaDownloadsModule : Module() {
  override fun definition() = ModuleDefinition {
    Name("LuqmaDownloads")

    AsyncFunction("savePdfToDownloads") Coroutine { requestedName: String, base64: String ->
      val activity = appContext.currentActivity ?: throw Exceptions.MissingActivity()
      val fileName = safePdfName(requestedName)
      val bytes = try {
        Base64.decode(base64, Base64.DEFAULT)
      } catch (error: IllegalArgumentException) {
        throw ReceiptSaveException(error)
      }
      try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          saveWithMediaStore(activity, fileName, bytes)
        } else {
          saveLegacy(fileName, bytes)
        }
      } catch (error: SecurityException) {
        throw StoragePermissionException(error)
      } catch (error: Exception) {
        throw ReceiptSaveException(error)
      }
    }
  }

  private fun saveWithMediaStore(
    activity: android.app.Activity,
    fileName: String,
    bytes: ByteArray
  ): String {
    val resolver = activity.contentResolver
    val values = ContentValues().apply {
      put(MediaStore.Downloads.DISPLAY_NAME, fileName)
      put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
      put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
      put(MediaStore.Downloads.IS_PENDING, 1)
    }
    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
      ?: throw IllegalStateException("Android did not create the Downloads entry")
    try {
      resolver.openOutputStream(uri, "w").use { output ->
        requireNotNull(output) { "Android did not open the receipt output stream" }
        output.write(bytes)
        output.flush()
      }
      values.clear()
      values.put(MediaStore.Downloads.IS_PENDING, 0)
      resolver.update(uri, values, null, null)
      return uri.toString()
    } catch (error: Exception) {
      resolver.delete(uri, null, null)
      throw error
    }
  }

  @Suppress("DEPRECATION")
  private fun saveLegacy(fileName: String, bytes: ByteArray): String {
    val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
    if (!downloads.exists() && !downloads.mkdirs()) {
      throw IllegalStateException("The Downloads directory is unavailable")
    }
    val destination = File(downloads, fileName)
    FileOutputStream(destination, false).use { output ->
      output.write(bytes)
      output.flush()
    }
    return "file://${destination.absolutePath}"
  }

  private fun safePdfName(requestedName: String): String {
    val clean = requestedName.substringAfterLast('/').substringAfterLast('\\')
      .replace(Regex("[^A-Za-z0-9._-]"), "-")
      .take(180)
      .ifBlank { "luqma-receipt.pdf" }
    return if (clean.endsWith(".pdf", ignoreCase = true)) clean else "$clean.pdf"
  }
}

private class StoragePermissionException(cause: Throwable) :
  CodedException("Storage access is required", cause)

private class ReceiptSaveException(cause: Throwable) :
  CodedException("The receipt could not be saved to Downloads", cause)
