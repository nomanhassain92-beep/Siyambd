package com.example.data

import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.PdfDocumentRecord
import com.example.pdf.PdfEngine
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Context.workspaceDataStore by preferencesDataStore(name = "folio_workspace")

class WorkspaceRepository(private val context: Context) {

  private val docsKey = stringPreferencesKey("recent_documents_json")
  private val darkThemeKey = booleanPreferencesKey("dark_theme_enabled")
  private val seededKey = booleanPreferencesKey("sample_seeded")
  private val adFreeKey = booleanPreferencesKey("ad_free_pro")
  private val exportPassesKey = intPreferencesKey("rewarded_export_passes")

  private val pdfDir: File
    get() = File(context.filesDir, "pdfs").apply { mkdirs() }

  private val thumbDir: File
    get() = File(context.filesDir, "thumbs").apply { mkdirs() }

  val recentDocumentsFlow: Flow<List<PdfDocumentRecord>> =
    context.workspaceDataStore.data.map { prefs ->
      parseRecords(prefs[docsKey] ?: "[]").filter { File(it.filePath).exists() }
    }

  val darkThemeFlow: Flow<Boolean> =
    context.workspaceDataStore.data.map { prefs -> prefs[darkThemeKey] ?: false }

  val isAdFreeFlow: Flow<Boolean> =
    context.workspaceDataStore.data.map { prefs -> prefs[adFreeKey] ?: false }

  val exportPassesFlow: Flow<Int> =
    context.workspaceDataStore.data.map { prefs -> prefs[exportPassesKey] ?: 0 }

  suspend fun setDarkTheme(enabled: Boolean) {
    context.workspaceDataStore.edit { it[darkThemeKey] = enabled }
  }

  suspend fun setAdFree(enabled: Boolean) {
    context.workspaceDataStore.edit { it[adFreeKey] = enabled }
  }

  suspend fun addExportPasses(amount: Int) {
    context.workspaceDataStore.edit { prefs ->
      val current = prefs[exportPassesKey] ?: 0
      prefs[exportPassesKey] = (current + amount).coerceAtLeast(0)
    }
  }

  suspend fun consumeExportPass(): Boolean {
    var consumed = false
    context.workspaceDataStore.edit { prefs ->
      val current = prefs[exportPassesKey] ?: 0
      if (current > 0) {
        prefs[exportPassesKey] = current - 1
        consumed = true
      }
    }
    return consumed
  }

  suspend fun ensureSampleDocumentSeeded() {
    val prefs = context.workspaceDataStore.data.first()
    val alreadySeeded = prefs[seededKey] ?: false
    val existing = parseRecords(prefs[docsKey] ?: "[]").filter { File(it.filePath).exists() }
    if (!alreadySeeded || existing.isEmpty()) {
      createSampleDocument()
      context.workspaceDataStore.edit { it[seededKey] = true }
    }
  }

  suspend fun createSampleDocument(): PdfDocumentRecord? =
    withContext(Dispatchers.IO) {
      val id = "sample_${UUID.randomUUID().toString().take(8)}"
      val file = File(pdfDir, "$id.pdf")
      val ok = PdfEngine.createSamplePortfolioPdf(context, file)
      if (!ok) return@withContext null
      val record = buildAndSaveRecord(id, "Pavilion_Portfolio_Sample.pdf", file, isSample = true)
      record
    }

  suspend fun createBlankDocument(title: String = "Untitled_Document.pdf"): PdfDocumentRecord? =
    withContext(Dispatchers.IO) {
      val id = UUID.randomUUID().toString().take(10)
      val file = File(pdfDir, "$id.pdf")
      val ok = PdfEngine.createBlankPdf(context, file)
      if (!ok) return@withContext null
      buildAndSaveRecord(id, title, file, isSample = false)
    }

  suspend fun importPdf(uri: Uri): PdfDocumentRecord? =
    withContext(Dispatchers.IO) {
      val id = UUID.randomUUID().toString().take(10)
      val displayName = resolveDisplayName(uri)
      val destFile = File(pdfDir, "$id.pdf")
      val ok = PdfEngine.importPdfFromUri(context, uri, destFile)
      if (!ok) return@withContext null
      buildAndSaveRecord(id, displayName, destFile, isSample = false)
    }

  suspend fun refreshDocumentMetadata(recordId: String) =
    withContext(Dispatchers.IO) {
      val current = recentDocumentsFlow.first()
      val target = current.find { it.id == recordId } ?: return@withContext
      val file = File(target.filePath)
      if (!file.exists()) return@withContext
      val pageCount = PdfEngine.getPageCount(file)
      val thumbPath = generateThumbnail(recordId, file)
      val updated =
        target.copy(
          pageCount = pageCount,
          fileSizeBytes = file.length(),
          lastModifiedMillis = System.currentTimeMillis(),
          thumbnailPath = thumbPath ?: target.thumbnailPath,
        )
      upsertRecord(updated)
    }

  suspend fun deleteDocument(record: PdfDocumentRecord) =
    withContext(Dispatchers.IO) {
      runCatching { File(record.filePath).delete() }
      record.thumbnailPath?.let { runCatching { File(it).delete() } }
      context.workspaceDataStore.edit { prefs ->
        val list = parseRecords(prefs[docsKey] ?: "[]").filterNot { it.id == record.id }
        prefs[docsKey] = encodeRecords(list)
      }
    }

  suspend fun getDocumentById(id: String): PdfDocumentRecord? {
    return recentDocumentsFlow.first().find { it.id == id }
  }

  private suspend fun buildAndSaveRecord(
    id: String,
    displayName: String,
    file: File,
    isSample: Boolean,
  ): PdfDocumentRecord {
    val pageCount = PdfEngine.getPageCount(file)
    val thumbPath = generateThumbnail(id, file)
    val record =
      PdfDocumentRecord(
        id = id,
        displayName = displayName,
        filePath = file.absolutePath,
        pageCount = pageCount,
        fileSizeBytes = file.length(),
        lastModifiedMillis = System.currentTimeMillis(),
        thumbnailPath = thumbPath,
        isSample = isSample,
      )
    upsertRecord(record)
    return record
  }

  private suspend fun generateThumbnail(id: String, file: File): String? {
    val bmp = PdfEngine.renderPageBitmap(file, 0, 420) ?: return null
    val thumbFile = File(thumbDir, "$id.jpg")
    runCatching {
      FileOutputStream(thumbFile).use { out ->
        bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
      }
    }
    bmp.recycle()
    return if (thumbFile.exists()) thumbFile.absolutePath else null
  }

  private suspend fun upsertRecord(record: PdfDocumentRecord) {
    context.workspaceDataStore.edit { prefs ->
      val current = parseRecords(prefs[docsKey] ?: "[]").toMutableList()
      current.removeAll { it.id == record.id }
      current.add(0, record)
      prefs[docsKey] = encodeRecords(current.take(25))
    }
  }

  private fun resolveDisplayName(uri: Uri): String {
    var result: String? = null
    if (uri.scheme == "content") {
      val cursor: Cursor? =
        runCatching { context.contentResolver.query(uri, null, null, null, null) }.getOrNull()
      cursor?.use {
        if (it.moveToFirst()) {
          val idx = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0) result = it.getString(idx)
        }
      }
    }
    val raw = result ?: uri.lastPathSegment ?: "Imported_Document.pdf"
    val clean = raw.substringAfterLast('/')
    return if (clean.endsWith(".pdf", ignoreCase = true)) clean else "$clean.pdf"
  }

  private fun parseRecords(jsonStr: String): List<PdfDocumentRecord> {
    return runCatching {
      val arr = JSONArray(jsonStr)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          add(
            PdfDocumentRecord(
              id = obj.getString("id"),
              displayName = obj.getString("displayName"),
              filePath = obj.getString("filePath"),
              pageCount = obj.optInt("pageCount", 1),
              fileSizeBytes = obj.optLong("fileSizeBytes", 0L),
              lastModifiedMillis = obj.optLong("lastModifiedMillis", 0L),
              thumbnailPath = obj.optString("thumbnailPath", "").takeIf { it.isNotEmpty() },
              isSample = obj.optBoolean("isSample", false),
            )
          )
        }
      }
    }.getOrElse { emptyList() }
  }

  private fun encodeRecords(list: List<PdfDocumentRecord>): String {
    val arr = JSONArray()
    for (rec in list) {
      val obj = JSONObject()
      obj.put("id", rec.id)
      obj.put("displayName", rec.displayName)
      obj.put("filePath", rec.filePath)
      obj.put("pageCount", rec.pageCount)
      obj.put("fileSizeBytes", rec.fileSizeBytes)
      obj.put("lastModifiedMillis", rec.lastModifiedMillis)
      obj.put("thumbnailPath", rec.thumbnailPath ?: "")
      obj.put("isSample", rec.isSample)
      arr.put(obj)
    }
    return arr.toString()
  }
}
