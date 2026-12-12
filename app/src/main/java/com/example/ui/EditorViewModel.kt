package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WorkspaceRepository
import com.example.model.EditorToolMode
import com.example.model.NormalizedPoint
import com.example.model.PdfDocumentRecord
import com.example.model.PdfFontStyle
import com.example.model.PdfImageElement
import com.example.model.PdfInkStroke
import com.example.model.PdfPageMeta
import com.example.model.PdfTextElement
import com.example.pdf.PdfEngine
import java.io.File
import java.io.FileInputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class EditorSnapshot(
  val textElements: List<PdfTextElement>,
  val imageElements: List<PdfImageElement>,
  val inkStrokes: List<PdfInkStroke>,
)

data class EditorUiState(
  val isLoading: Boolean = true,
  val isSaving: Boolean = false,
  val document: PdfDocumentRecord? = null,
  val pages: List<PdfPageMeta> = emptyList(),
  val currentPageIndex: Int = 0,
  val currentPageBitmap: Bitmap? = null,
  val textElements: List<PdfTextElement> = emptyList(),
  val imageElements: List<PdfImageElement> = emptyList(),
  val inkStrokes: List<PdfInkStroke> = emptyList(),
  val activeInkStroke: PdfInkStroke? = null,
  val toolMode: EditorToolMode = EditorToolMode.SELECT,
  val selectedTextId: String? = null,
  val selectedImageId: String? = null,
  val zoomScale: Float = 1f,
  val inkColorArgb: Int = 0xFFF05D43.toInt(),
  val inkWidthPt: Float = 3.5f,
  val canUndo: Boolean = false,
  val canRedo: Boolean = false,
  val hasUnsavedChanges: Boolean = false,
  val statusMessage: String? = null,
  val errorMessage: String? = null,
)

class EditorViewModel(application: Application) : AndroidViewModel(application) {
  private val appContext = application.applicationContext
  private val repository = WorkspaceRepository(appContext)

  private val _uiState = MutableStateFlow(EditorUiState())
  val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

  private val undoStack = ArrayDeque<EditorSnapshot>()
  private val redoStack = ArrayDeque<EditorSnapshot>()
  private val renderedPagesCache = mutableMapOf<Int, Bitmap>()

  private var loadedDocId: String? = null

  fun loadDocument(documentId: String) {
    if (loadedDocId == documentId && _uiState.value.document != null) return
    loadedDocId = documentId
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, errorMessage = null) }
      val record = repository.getDocumentById(documentId)
      if (record == null || !File(record.filePath).exists()) {
        _uiState.update {
          it.copy(isLoading = false, errorMessage = "PDF document could not be found.")
        }
        return@launch
      }

      val file = File(record.filePath)
      val extracted = PdfEngine.extractDocumentStructure(appContext, file)
      val firstBitmap = PdfEngine.renderPageBitmap(file, 0, 1400)
      renderedPagesCache.clear()
      if (firstBitmap != null) renderedPagesCache[0] = firstBitmap
      undoStack.clear()
      redoStack.clear()

      _uiState.update {
        it.copy(
          isLoading = false,
          document = record,
          pages = extracted.pages,
          currentPageIndex = 0,
          currentPageBitmap = firstBitmap,
          textElements = extracted.textElements,
          imageElements = extracted.imageElements,
          inkStrokes = emptyList(),
          selectedTextId = null,
          selectedImageId = null,
          hasUnsavedChanges = false,
          canUndo = false,
          canRedo = false,
        )
      }
    }
  }

  fun selectPage(pageIndex: Int) {
    val state = _uiState.value
    val doc = state.document ?: return
    val clamped = pageIndex.coerceIn(0, (state.pages.size - 1).coerceAtLeast(0))
    if (clamped == state.currentPageIndex && state.currentPageBitmap != null) return

    viewModelScope.launch {
      val cached = renderedPagesCache[clamped]
      val bmp =
        cached
          ?: PdfEngine.renderPageBitmap(File(doc.filePath), clamped, 1400)?.also {
            renderedPagesCache[clamped] = it
          }
      _uiState.update {
        it.copy(
          currentPageIndex = clamped,
          currentPageBitmap = bmp,
          selectedTextId = null,
          selectedImageId = null,
        )
      }
    }
  }

  fun setToolMode(mode: EditorToolMode) {
    _uiState.update {
      it.copy(
        toolMode = mode,
        selectedTextId = if (mode == EditorToolMode.INK || mode == EditorToolMode.PAN) null else it.selectedTextId,
        selectedImageId = if (mode == EditorToolMode.INK || mode == EditorToolMode.PAN) null else it.selectedImageId,
      )
    }
  }

  fun setZoomScale(scale: Float) {
    _uiState.update { it.copy(zoomScale = scale.coerceIn(1f, 3.5f)) }
  }

  fun selectTextElement(id: String?) {
    _uiState.update {
      it.copy(
        selectedTextId = id,
        selectedImageId = null,
        toolMode = if (id != null && it.toolMode == EditorToolMode.PAN) EditorToolMode.SELECT else it.toolMode,
      )
    }
  }

  fun selectImageElement(id: String?) {
    _uiState.update {
      it.copy(
        selectedImageId = id,
        selectedTextId = null,
        toolMode = if (id != null && it.toolMode == EditorToolMode.PAN) EditorToolMode.SELECT else it.toolMode,
      )
    }
  }

  fun clearSelection() {
    _uiState.update { it.copy(selectedTextId = null, selectedImageId = null) }
  }

  private fun pushSnapshotForUndo() {
    val s = _uiState.value
    undoStack.addLast(EditorSnapshot(s.textElements, s.imageElements, s.inkStrokes))
    if (undoStack.size > 30) undoStack.removeFirst()
    redoStack.clear()
  }

  fun undo() {
    if (undoStack.isEmpty()) return
    val current = _uiState.value
    redoStack.addLast(EditorSnapshot(current.textElements, current.imageElements, current.inkStrokes))
    val prev = undoStack.removeLast()
    _uiState.update {
      it.copy(
        textElements = prev.textElements,
        imageElements = prev.imageElements,
        inkStrokes = prev.inkStrokes,
        selectedTextId = null,
        selectedImageId = null,
        canUndo = undoStack.isNotEmpty(),
        canRedo = redoStack.isNotEmpty(),
        hasUnsavedChanges = true,
      )
    }
  }

  fun redo() {
    if (redoStack.isEmpty()) return
    val current = _uiState.value
    undoStack.addLast(EditorSnapshot(current.textElements, current.imageElements, current.inkStrokes))
    val next = redoStack.removeLast()
    _uiState.update {
      it.copy(
        textElements = next.textElements,
        imageElements = next.imageElements,
        inkStrokes = next.inkStrokes,
        selectedTextId = null,
        selectedImageId = null,
        canUndo = undoStack.isNotEmpty(),
        canRedo = redoStack.isNotEmpty(),
        hasUnsavedChanges = true,
      )
    }
  }

  fun addNewTextElement(
    normX: Float = 0.14f,
    normY: Float = 0.22f,
    initialText: String = "Double tap to edit text",
  ) {
    pushSnapshotForUndo()
    val pageIdx = _uiState.value.currentPageIndex
    val newId = UUID.randomUUID().toString()
    val elem =
      PdfTextElement(
        id = newId,
        pageIndex = pageIdx,
        originalText = "",
        text = initialText,
        normX = normX.coerceIn(0.02f, 0.65f),
        normY = normY.coerceIn(0.02f, 0.85f),
        normWidth = 0.45f,
        normHeight = 0.055f,
        origNormX = normX,
        origNormY = normY,
        origNormWidth = 0.45f,
        origNormHeight = 0.055f,
        fontSizePt = 14f,
        textColorArgb = 0xFF0F172A.toInt(),
        coverColorArgb = null,
        fontStyle = PdfFontStyle.SANS_BOLD,
        isOriginal = false,
        isModified = true,
      )
    _uiState.update {
      it.copy(
        textElements = it.textElements + elem,
        selectedTextId = newId,
        selectedImageId = null,
        toolMode = EditorToolMode.TEXT,
        canUndo = undoStack.isNotEmpty(),
        canRedo = false,
        hasUnsavedChanges = true,
      )
    }
  }

  fun updateTextElement(
    id: String,
    newText: String,
    fontSizePt: Float,
    fontStyle: PdfFontStyle,
    textColorArgb: Int,
    coverColorArgb: Int?,
  ) {
    pushSnapshotForUndo()
    _uiState.update { state ->
      val updated =
        state.textElements.map { el ->
          if (el.id == id) {
            el.copy(
              text = newText,
              fontSizePt = fontSizePt.coerceIn(7f, 72f),
              fontStyle = fontStyle,
              textColorArgb = textColorArgb,
              coverColorArgb = coverColorArgb,
              isDeleted = false,
              isModified = true,
            )
          } else el
        }
      state.copy(
        textElements = updated,
        canUndo = undoStack.isNotEmpty(),
        canRedo = false,
        hasUnsavedChanges = true,
      )
    }
  }

  fun moveOrResizeTextElement(
    id: String,
    deltaNormX: Float = 0f,
    deltaNormY: Float = 0f,
    deltaNormW: Float = 0f,
    deltaNormH: Float = 0f,
    recordUndo: Boolean = false,
  ) {
    if (recordUndo) pushSnapshotForUndo()
    _uiState.update { state ->
      val updated =
        state.textElements.map { el ->
          if (el.id == id) {
            val nw = (el.normWidth + deltaNormW).coerceIn(0.08f, 0.95f)
            val nh = (el.normHeight + deltaNormH).coerceIn(0.02f, 0.8f)
            val nx = (el.normX + deltaNormX).coerceIn(0f, 1f - nw)
            val ny = (el.normY + deltaNormY).coerceIn(0f, 1f - nh)
            el.copy(
              normX = nx,
              normY = ny,
              normWidth = nw,
              normHeight = nh,
              isModified = true,
            )
          } else el
        }
      state.copy(
        textElements = updated,
        canUndo = undoStack.isNotEmpty(),
        canRedo = redoStack.isNotEmpty(),
        hasUnsavedChanges = true,
      )
    }
  }

  fun deleteTextElement(id: String) {
    pushSnapshotForUndo()
    _uiState.update { state ->
      val updated =
        state.textElements.mapNotNull { el ->
          if (el.id != id) el
          else if (!el.isOriginal) null
          else el.copy(isDeleted = true, isModified = true)
        }
      state.copy(
        textElements = updated,
        selectedTextId = null,
        canUndo = undoStack.isNotEmpty(),
        canRedo = false,
        hasUnsavedChanges = true,
      )
    }
  }

  fun resetTextElement(id: String) {
    pushSnapshotForUndo()
    _uiState.update { state ->
      val updated =
        state.textElements.map { el ->
          if (el.id == id && el.isOriginal) {
            el.copy(
              text = el.originalText,
              normX = el.origNormX,
              normY = el.origNormY,
              normWidth = el.origNormWidth,
              normHeight = el.origNormHeight,
              isDeleted = false,
              isModified = false,
            )
          } else el
        }
      state.copy(
        textElements = updated,
        canUndo = undoStack.isNotEmpty(),
        canRedo = false,
        hasUnsavedChanges = true,
      )
    }
  }

  fun replaceOrAddImageFromUri(uri: Uri, targetImageId: String?) {
    viewModelScope.launch(Dispatchers.IO) {
      val bmp = PdfEngine.decodeSampledUriBitmap(appContext, uri, 1400)
      if (bmp == null) {
        _uiState.update { it.copy(errorMessage = "Could not load selected image.") }
        return@launch
      }
      withContext(Dispatchers.Main) { applyImageBitmap(bmp, targetImageId) }
    }
  }

  fun replaceOrAddImageFromDrawable(@DrawableRes drawableRes: Int, targetImageId: String?) {
    viewModelScope.launch(Dispatchers.IO) {
      val bmp = PdfEngine.decodeSampledResourceBitmap(appContext, drawableRes, 1200)
      withContext(Dispatchers.Main) { applyImageBitmap(bmp, targetImageId) }
    }
  }

  private fun applyImageBitmap(bitmap: Bitmap, targetImageId: String?) {
    pushSnapshotForUndo()
    if (targetImageId != null) {
      _uiState.update { state ->
        val updated =
          state.imageElements.map { img ->
            if (img.id == targetImageId) {
              img.copy(
                replacementBitmap = bitmap,
                isReplaced = true,
                isDeleted = false,
              )
            } else img
          }
        state.copy(
          imageElements = updated,
          selectedImageId = targetImageId,
          canUndo = undoStack.isNotEmpty(),
          canRedo = false,
          hasUnsavedChanges = true,
          statusMessage = "Image replaced cleanly",
        )
      }
    } else {
      val pageIdx = _uiState.value.currentPageIndex
      val pageMeta = _uiState.value.pages.getOrNull(pageIdx)
      val pageRatio = if (pageMeta != null) pageMeta.widthPt / pageMeta.heightPt else 0.707f
      val imgAspect = bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1)
      val normW = 0.48f
      val normH = (normW * pageRatio / imgAspect).coerceIn(0.10f, 0.55f)
      val newId = UUID.randomUUID().toString()
      val newElem =
        PdfImageElement(
          id = newId,
          pageIndex = pageIdx,
          xObjectName = null,
          normX = 0.26f,
          normY = 0.25f,
          normWidth = normW,
          normHeight = normH,
          origNormX = 0.26f,
          origNormY = 0.25f,
          origNormWidth = normW,
          origNormHeight = normH,
          displayBitmap = bitmap,
          replacementBitmap = bitmap,
          isOriginal = false,
          isReplaced = true,
        )
      _uiState.update {
        it.copy(
          imageElements = it.imageElements + newElem,
          selectedImageId = newId,
          selectedTextId = null,
          toolMode = EditorToolMode.IMAGE,
          canUndo = undoStack.isNotEmpty(),
          canRedo = false,
          hasUnsavedChanges = true,
          statusMessage = "Image added to page",
        )
      }
    }
  }

  fun moveOrResizeImageElement(
    id: String,
    deltaNormX: Float = 0f,
    deltaNormY: Float = 0f,
    deltaNormW: Float = 0f,
    deltaNormH: Float = 0f,
    recordUndo: Boolean = false,
  ) {
    if (recordUndo) pushSnapshotForUndo()
    _uiState.update { state ->
      val updated =
        state.imageElements.map { img ->
          if (img.id == id) {
            val nw = (img.normWidth + deltaNormW).coerceIn(0.06f, 0.96f)
            val nh = (img.normHeight + deltaNormH).coerceIn(0.05f, 0.96f)
            val nx = (img.normX + deltaNormX).coerceIn(0f, 1f - nw)
            val ny = (img.normY + deltaNormY).coerceIn(0f, 1f - nh)
            img.copy(
              normX = nx,
              normY = ny,
              normWidth = nw,
              normHeight = nh,
              isMovedOrResized = true,
            )
          } else img
        }
      state.copy(
        imageElements = updated,
        canUndo = undoStack.isNotEmpty(),
        canRedo = redoStack.isNotEmpty(),
        hasUnsavedChanges = true,
      )
    }
  }

  fun rotateImageElement(id: String) {
    pushSnapshotForUndo()
    _uiState.update { state ->
      val updated =
        state.imageElements.map { img ->
          if (img.id == id) {
            img.copy(rotationDegrees = (img.rotationDegrees + 90) % 360)
          } else img
        }
      state.copy(
        imageElements = updated,
        canUndo = undoStack.isNotEmpty(),
        canRedo = false,
        hasUnsavedChanges = true,
      )
    }
  }

  fun updateImageAlpha(id: String, alpha: Float) {
    _uiState.update { state ->
      val updated =
        state.imageElements.map { img ->
          if (img.id == id) img.copy(alpha = alpha.coerceIn(0.15f, 1f)) else img
        }
      state.copy(imageElements = updated, hasUnsavedChanges = true)
    }
  }

  fun deleteImageElement(id: String) {
    pushSnapshotForUndo()
    _uiState.update { state ->
      val updated =
        state.imageElements.mapNotNull { img ->
          if (img.id != id) img
          else if (!img.isOriginal) null
          else img.copy(isDeleted = true)
        }
      state.copy(
        imageElements = updated,
        selectedImageId = null,
        canUndo = undoStack.isNotEmpty(),
        canRedo = false,
        hasUnsavedChanges = true,
      )
    }
  }

  fun resetImageElement(id: String) {
    pushSnapshotForUndo()
    _uiState.update { state ->
      val updated =
        state.imageElements.map { img ->
          if (img.id == id && img.isOriginal) {
            img.copy(
              normX = img.origNormX,
              normY = img.origNormY,
              normWidth = img.origNormWidth,
              normHeight = img.origNormHeight,
              replacementBitmap = null,
              rotationDegrees = 0,
              alpha = 1f,
              isDeleted = false,
              isReplaced = false,
              isMovedOrResized = false,
            )
          } else img
        }
      state.copy(
        imageElements = updated,
        canUndo = undoStack.isNotEmpty(),
        canRedo = false,
        hasUnsavedChanges = true,
      )
    }
  }

  fun recordSnapshotBeforeGesture() {
    pushSnapshotForUndo()
    _uiState.update { it.copy(canUndo = undoStack.isNotEmpty(), canRedo = false) }
  }

  fun setInkStyle(colorArgb: Int, widthPt: Float) {
    _uiState.update { it.copy(inkColorArgb = colorArgb, inkWidthPt = widthPt) }
  }

  fun startInkStroke(point: NormalizedPoint) {
    val s = _uiState.value
    val stroke =
      PdfInkStroke(
        id = UUID.randomUUID().toString(),
        pageIndex = s.currentPageIndex,
        points = listOf(point),
        colorArgb = s.inkColorArgb,
        strokeWidthPt = s.inkWidthPt,
      )
    _uiState.update { it.copy(activeInkStroke = stroke) }
  }

  fun appendInkPoint(point: NormalizedPoint) {
    _uiState.update { state ->
      val current = state.activeInkStroke ?: return@update state
      state.copy(activeInkStroke = current.copy(points = current.points + point))
    }
  }

  fun finishInkStroke() {
    val current = _uiState.value.activeInkStroke ?: return
    if (current.points.size >= 2) {
      pushSnapshotForUndo()
      _uiState.update {
        it.copy(
          inkStrokes = it.inkStrokes + current,
          activeInkStroke = null,
          canUndo = undoStack.isNotEmpty(),
          canRedo = false,
          hasUnsavedChanges = true,
        )
      }
    } else {
      _uiState.update { it.copy(activeInkStroke = null) }
    }
  }

  fun saveToWorkspace(onComplete: (Boolean) -> Unit = {}) {
    val state = _uiState.value
    val doc = state.document ?: return
    val file = File(doc.filePath)
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true, errorMessage = null) }
      val ok =
        PdfEngine.saveEditedPdf(
          context = appContext,
          sourceFile = file,
          outputFile = file,
          textElements = state.textElements,
          imageElements = state.imageElements,
          inkStrokes = state.inkStrokes,
        )
      if (ok) {
        repository.refreshDocumentMetadata(doc.id)
        val updatedDoc = repository.getDocumentById(doc.id) ?: doc
        val extracted = PdfEngine.extractDocumentStructure(appContext, file)
        renderedPagesCache.clear()
        val pageIdx = state.currentPageIndex.coerceIn(0, (extracted.pages.size - 1).coerceAtLeast(0))
        val bmp =
          PdfEngine.renderPageBitmap(file, pageIdx, 1400)?.also {
            renderedPagesCache[pageIdx] = it
          }
        undoStack.clear()
        redoStack.clear()
        _uiState.update {
          it.copy(
            isSaving = false,
            document = updatedDoc,
            pages = extracted.pages,
            currentPageIndex = pageIdx,
            currentPageBitmap = bmp,
            textElements = extracted.textElements,
            imageElements = extracted.imageElements,
            inkStrokes = emptyList(),
            selectedTextId = null,
            selectedImageId = null,
            hasUnsavedChanges = false,
            canUndo = false,
            canRedo = false,
            statusMessage = "Changes saved to PDF",
          )
        }
      } else {
        _uiState.update {
          it.copy(isSaving = false, errorMessage = "Failed to save PDF edits.")
        }
      }
      onComplete(ok)
    }
  }

  fun exportPdfToUri(targetUri: Uri) {
    val state = _uiState.value
    val doc = state.document ?: return
    val sourceFile = File(doc.filePath)
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true, errorMessage = null) }
      val tempExport = File(appContext.cacheDir, "export_${doc.id}.pdf")
      val baked =
        if (state.hasUnsavedChanges) {
          PdfEngine.saveEditedPdf(
            context = appContext,
            sourceFile = sourceFile,
            outputFile = tempExport,
            textElements = state.textElements,
            imageElements = state.imageElements,
            inkStrokes = state.inkStrokes,
          )
        } else {
          withContext(Dispatchers.IO) {
            runCatching {
                sourceFile.copyTo(tempExport, overwrite = true)
                true
              }
              .getOrElse { false }
          }
        }

      val copied =
        if (baked) {
          withContext(Dispatchers.IO) {
            runCatching {
                appContext.contentResolver.openOutputStream(targetUri)?.use { out ->
                  FileInputStream(tempExport).use { input -> input.copyTo(out) }
                } != null
              }
              .getOrElse { false }
          }
        } else false

      _uiState.update {
        it.copy(
          isSaving = false,
          statusMessage = if (copied) "PDF exported successfully" else null,
          errorMessage = if (!copied) "Export failed. Please try again." else null,
        )
      }
    }
  }

  suspend fun prepareShareFile(): File? {
    val state = _uiState.value
    val doc = state.document ?: return null
    val sourceFile = File(doc.filePath)
    val shareFile = File(appContext.cacheDir, doc.displayName)
    val ok =
      if (state.hasUnsavedChanges) {
        PdfEngine.saveEditedPdf(
          context = appContext,
          sourceFile = sourceFile,
          outputFile = shareFile,
          textElements = state.textElements,
          imageElements = state.imageElements,
          inkStrokes = state.inkStrokes,
        )
      } else {
        withContext(Dispatchers.IO) {
          runCatching {
              sourceFile.copyTo(shareFile, overwrite = true)
              true
            }
            .getOrElse { false }
        }
      }
    return if (ok && shareFile.exists()) shareFile else null
  }

  fun mutatePage(action: PdfEngine.PageStructureAction) {
    val state = _uiState.value
    val doc = state.document ?: return
    val file = File(doc.filePath)
    viewModelScope.launch {
      _uiState.update { it.copy(isSaving = true) }
      // Bake any unsaved edits before altering page structure so nothing is lost
      if (state.hasUnsavedChanges) {
        PdfEngine.saveEditedPdf(
          context = appContext,
          sourceFile = file,
          outputFile = file,
          textElements = state.textElements,
          imageElements = state.imageElements,
          inkStrokes = state.inkStrokes,
        )
      }
      val ok = PdfEngine.mutatePageStructure(appContext, file, action)
      if (ok) {
        repository.refreshDocumentMetadata(doc.id)
        val updatedDoc = repository.getDocumentById(doc.id) ?: doc
        val extracted = PdfEngine.extractDocumentStructure(appContext, file)
        renderedPagesCache.clear()
        val nextIndex =
          when (action) {
            is PdfEngine.PageStructureAction.AddBlankAfter ->
              (action.pageIndex + 1).coerceIn(0, (extracted.pages.size - 1).coerceAtLeast(0))
            is PdfEngine.PageStructureAction.DeletePage ->
              (action.pageIndex - 1).coerceIn(0, (extracted.pages.size - 1).coerceAtLeast(0))
            is PdfEngine.PageStructureAction.RotatePage ->
              action.pageIndex.coerceIn(0, (extracted.pages.size - 1).coerceAtLeast(0))
          }
        val bmp =
          PdfEngine.renderPageBitmap(file, nextIndex, 1400)?.also {
            renderedPagesCache[nextIndex] = it
          }
        undoStack.clear()
        redoStack.clear()
        _uiState.update {
          it.copy(
            isSaving = false,
            document = updatedDoc,
            pages = extracted.pages,
            currentPageIndex = nextIndex,
            currentPageBitmap = bmp,
            textElements = extracted.textElements,
            imageElements = extracted.imageElements,
            inkStrokes = emptyList(),
            selectedTextId = null,
            selectedImageId = null,
            hasUnsavedChanges = false,
            canUndo = false,
            canRedo = false,
            statusMessage = "Page layout updated",
          )
        }
      } else {
        _uiState.update { it.copy(isSaving = false, errorMessage = "Unable to update page.") }
      }
    }
  }

  fun consumeMessages() {
    _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
  }
}
