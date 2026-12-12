package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.EditorToolMode
import com.example.model.NormalizedPoint
import com.example.model.PdfFontStyle
import com.example.model.PdfImageElement
import com.example.model.PdfTextElement
import com.example.ui.theme.CoralInk
import com.example.ui.theme.DeepCobalt
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaFamily
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun EditorScreen(
  documentId: String,
  viewModel: EditorViewModel,
  monetizationViewModel: MonetizationViewModel,
  onNavigateBack: () -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val isAdFree by monetizationViewModel.isAdFree.collectAsStateWithLifecycle()
  val exportPasses by monetizationViewModel.exportPasses.collectAsStateWithLifecycle()
  val adState by monetizationViewModel.adState.collectAsStateWithLifecycle()
  val billingState by monetizationViewModel.billingState.collectAsStateWithLifecycle()
  val monetizationMsg by monetizationViewModel.feedbackMessage.collectAsStateWithLifecycle()

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  var showTextEditorId by remember { mutableStateOf<String?>(null) }
  var showImagePickerForId by remember { mutableStateOf<String?>(null) }
  var showInsertImageSheet by remember { mutableStateOf(false) }
  var showElementsSheet by remember { mutableStateOf(false) }
  var showPagesSheet by remember { mutableStateOf(false) }
  var showExportSheet by remember { mutableStateOf(false) }
  var showProGateSheet by remember { mutableStateOf(false) }
  var pendingExportAction by remember { mutableStateOf<(() -> Unit)?>(null) }
  var panOffset by remember { mutableStateOf(Offset.Zero) }

  LaunchedEffect(documentId) { viewModel.loadDocument(documentId) }

  LaunchedEffect(uiState.statusMessage, uiState.errorMessage, monetizationMsg, billingState.statusMessage) {
    val msg =
      uiState.errorMessage
        ?: uiState.statusMessage
        ?: monetizationMsg
        ?: billingState.statusMessage
        ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.consumeMessages()
    monetizationViewModel.consumeMessages()
  }

  BackHandler { onNavigateBack() }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
      if (uri != null) {
        viewModel.replaceOrAddImageFromUri(uri, showImagePickerForId)
      }
      showImagePickerForId = null
      showInsertImageSheet = false
    }

  val exportPdfLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
      if (uri != null) {
        viewModel.exportPdfToUri(uri)
      }
    }

  val pageTextElements =
    remember(uiState.textElements, uiState.currentPageIndex) {
      uiState.textElements.filter { it.pageIndex == uiState.currentPageIndex && !it.isDeleted }
    }
  val pageImageElements =
    remember(uiState.imageElements, uiState.currentPageIndex) {
      uiState.imageElements.filter { it.pageIndex == uiState.currentPageIndex && !it.isDeleted }
    }
  val pageStrokes =
    remember(uiState.inkStrokes, uiState.currentPageIndex, uiState.activeInkStroke) {
      uiState.inkStrokes.filter { it.pageIndex == uiState.currentPageIndex } +
        listOfNotNull(uiState.activeInkStroke)
    }

  val selectedText = pageTextElements.find { it.id == uiState.selectedTextId }
  val selectedImage = pageImageElements.find { it.id == uiState.selectedImageId }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      EditorTopBar(
        title = uiState.document?.displayName ?: "Loading...",
        hasUnsavedChanges = uiState.hasUnsavedChanges,
        canUndo = uiState.canUndo,
        canRedo = uiState.canRedo,
        elementCount = pageTextElements.size + pageImageElements.size,
        onBack = onNavigateBack,
        onUndo = viewModel::undo,
        onRedo = viewModel::redo,
        onOpenElements = { showElementsSheet = true },
        onOpenExport = { showExportSheet = true },
      )
    },
    bottomBar = {
      EditorBottomToolbar(
        activeMode = uiState.toolMode,
        inkColorArgb = uiState.inkColorArgb,
        onSelectMode = { mode ->
          when (mode) {
            EditorToolMode.IMAGE -> {
              viewModel.setToolMode(EditorToolMode.IMAGE)
            }
            else -> viewModel.setToolMode(mode)
          }
        },
        onAddText = { viewModel.addNewTextElement() },
        onAddImage = {
          showImagePickerForId = null
          showInsertImageSheet = true
        },
        onSelectInkColor = { colorArgb -> viewModel.setInkStyle(colorArgb, uiState.inkWidthPt) },
        onOpenPages = { showPagesSheet = true },
      )
    },
  ) { innerPadding ->
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .padding(innerPadding)
    ) {
      if (uiState.isLoading) {
        Column(
          modifier = Modifier.align(Alignment.Center),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          CircularProgressIndicator()
          Text("Parsing PDF text & embedded images...", style = MaterialTheme.typography.bodyMedium)
        }
      } else {
        // Main Interactive PDF Canvas Viewport
        BoxWithConstraints(
          modifier =
            Modifier.fillMaxSize()
              .pointerInput(uiState.toolMode) {
                if (uiState.toolMode == EditorToolMode.PAN) {
                  detectTransformGestures { _, pan, zoom, _ ->
                    val newZoom = (uiState.zoomScale * zoom).coerceIn(1f, 3.5f)
                    viewModel.setZoomScale(newZoom)
                    panOffset =
                      if (newZoom <= 1.01f) Offset.Zero
                      else panOffset + pan
                  }
                }
              }
              .padding(16.dp),
          contentAlignment = Alignment.Center,
        ) {
          val pageMeta = uiState.pages.getOrNull(uiState.currentPageIndex)
          val aspect =
            if (pageMeta != null && pageMeta.heightPt > 0f) pageMeta.widthPt / pageMeta.heightPt
            else 0.707f

          val availW = maxWidth
          val availH = (maxHeight - 56.dp).coerceAtLeast(180.dp)
          val fitW: androidx.compose.ui.unit.Dp
          val fitH: androidx.compose.ui.unit.Dp
          if (availW / availH > aspect) {
            fitH = availH
            fitW = availH * aspect
          } else {
            fitW = availW
            fitH = availW / aspect
          }

          val density = LocalDensity.current
          val canvasWidthPx = with(density) { fitW.toPx() }
          val canvasHeightPx = with(density) { fitH.toPx() }
          val ptToPxScale =
            if (pageMeta != null && pageMeta.widthPt > 0f) canvasWidthPx / pageMeta.widthPt
            else 1f

          Box(
            modifier =
              Modifier.size(fitW, fitH)
                .graphicsLayer {
                  scaleX = uiState.zoomScale
                  scaleY = uiState.zoomScale
                  translationX = panOffset.x
                  translationY = panOffset.y
                }
                .shadow(12.dp, RoundedCornerShape(4.dp))
                .background(Color.White)
                .pointerInput(uiState.toolMode, canvasWidthPx, canvasHeightPx) {
                  if (uiState.toolMode == EditorToolMode.INK) {
                    detectDragGestures(
                      onDragStart = { offset ->
                        val nx = (offset.x / canvasWidthPx).coerceIn(0f, 1f)
                        val ny = (offset.y / canvasHeightPx).coerceIn(0f, 1f)
                        viewModel.startInkStroke(NormalizedPoint(nx, ny))
                      },
                      onDrag = { change, _ ->
                        change.consume()
                        val nx = (change.position.x / canvasWidthPx).coerceIn(0f, 1f)
                        val ny = (change.position.y / canvasHeightPx).coerceIn(0f, 1f)
                        viewModel.appendInkPoint(NormalizedPoint(nx, ny))
                      },
                      onDragEnd = { viewModel.finishInkStroke() },
                      onDragCancel = { viewModel.finishInkStroke() },
                    )
                  } else if (uiState.toolMode != EditorToolMode.PAN) {
                    detectTapGestures(
                      onTap = { viewModel.clearSelection() }
                    )
                  }
                }
                .testTag("pdf_page_canvas")
          ) {
            // 1. Native PDFRenderer Page Bitmap
            val pageBmp = uiState.currentPageBitmap
            if (pageBmp != null && !pageBmp.isRecycled) {
              Image(
                bitmap = pageBmp.asImageBitmap(),
                contentDescription = "PDF page ${uiState.currentPageIndex + 1}",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
              )
            }

            // 2. Deleted / Replaced / Moved Image Masks + Updated Image Overlays
            uiState.imageElements
              .filter { it.pageIndex == uiState.currentPageIndex }
              .forEach { img ->
                // Cover original area if original image was deleted or moved/replaced/rotated/alpha
                val needsMask =
                  img.isOriginal &&
                    (img.isDeleted || img.isReplaced || img.isMovedOrResized || img.rotationDegrees != 0 || img.alpha < 0.99f)
                if (needsMask) {
                  Box(
                    modifier =
                      Modifier.offset {
                          IntOffset(
                            (img.origNormX * canvasWidthPx).roundToInt(),
                            (img.origNormY * canvasHeightPx).roundToInt(),
                          )
                        }
                        .size(
                          width = with(density) { (img.origNormWidth * canvasWidthPx).toDp() },
                          height = with(density) { (img.origNormHeight * canvasHeightPx).toDp() },
                        )
                        .background(Color(img.coverColorArgb))
                  )
                }

                if (!img.isDeleted) {
                  InteractiveImageOverlay(
                    element = img,
                    isSelected = img.id == uiState.selectedImageId,
                    interactive = uiState.toolMode != EditorToolMode.INK && uiState.toolMode != EditorToolMode.PAN,
                    showHintOutline =
                      uiState.toolMode == EditorToolMode.IMAGE ||
                        uiState.toolMode == EditorToolMode.SELECT,
                    canvasWidthPx = canvasWidthPx,
                    canvasHeightPx = canvasHeightPx,
                    onTap = {
                      if (img.id == uiState.selectedImageId) {
                        showImagePickerForId = img.id
                      } else {
                        viewModel.selectImageElement(img.id)
                      }
                    },
                    onDragStart = { viewModel.recordSnapshotBeforeGesture() },
                    onMove = { dx, dy ->
                      viewModel.moveOrResizeImageElement(
                        id = img.id,
                        deltaNormX = dx / canvasWidthPx,
                        deltaNormY = dy / canvasHeightPx,
                      )
                    },
                    onResize = { dw, dh ->
                      viewModel.moveOrResizeImageElement(
                        id = img.id,
                        deltaNormW = dw / canvasWidthPx,
                        deltaNormH = dh / canvasHeightPx,
                      )
                    },
                  )
                }
              }

            // 3. Deleted / Modified Text Masks + Interactive Text Overlays
            uiState.textElements
              .filter { it.pageIndex == uiState.currentPageIndex }
              .forEach { txt ->
                if (txt.isOriginal && (txt.isModified || txt.isDeleted) && txt.coverColorArgb != null) {
                  Box(
                    modifier =
                      Modifier.offset {
                          IntOffset(
                            ((txt.origNormX * canvasWidthPx) - 2f).roundToInt(),
                            ((txt.origNormY * canvasHeightPx) - 2f).roundToInt(),
                          )
                        }
                        .size(
                          width = with(density) { (txt.origNormWidth * canvasWidthPx + 4f).toDp() },
                          height = with(density) { (txt.origNormHeight * canvasHeightPx + 4f).toDp() },
                        )
                        .background(Color(txt.coverColorArgb))
                  )
                }

                if (!txt.isDeleted) {
                  InteractiveTextOverlay(
                    element = txt,
                    isSelected = txt.id == uiState.selectedTextId,
                    interactive = uiState.toolMode != EditorToolMode.INK && uiState.toolMode != EditorToolMode.PAN,
                    showHintOutline =
                      uiState.toolMode == EditorToolMode.TEXT ||
                        uiState.toolMode == EditorToolMode.SELECT,
                    canvasWidthPx = canvasWidthPx,
                    canvasHeightPx = canvasHeightPx,
                    ptToPxScale = ptToPxScale,
                    onTap = {
                      if (txt.id == uiState.selectedTextId) {
                        showTextEditorId = txt.id
                      } else {
                        viewModel.selectTextElement(txt.id)
                      }
                    },
                    onDragStart = { viewModel.recordSnapshotBeforeGesture() },
                    onMove = { dx, dy ->
                      viewModel.moveOrResizeTextElement(
                        id = txt.id,
                        deltaNormX = dx / canvasWidthPx,
                        deltaNormY = dy / canvasHeightPx,
                      )
                    },
                    onResize = { dw, dh ->
                      viewModel.moveOrResizeTextElement(
                        id = txt.id,
                        deltaNormW = dw / canvasWidthPx,
                        deltaNormH = dh / canvasHeightPx,
                      )
                    },
                  )
                }
              }

            // 4. Ink Strokes Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
              for (stroke in pageStrokes) {
                if (stroke.points.size < 2) continue
                val path = Path()
                val p0 = stroke.points.first()
                path.moveTo(p0.x * size.width, p0.y * size.height)
                for (i in 1 until stroke.points.size) {
                  val pt = stroke.points[i]
                  path.lineTo(pt.x * size.width, pt.y * size.height)
                }
                drawPath(
                  path = path,
                  color = Color(stroke.colorArgb).copy(alpha = stroke.alpha),
                  style =
                    Stroke(
                      width = stroke.strokeWidthPt * ptToPxScale,
                      cap = StrokeCap.Round,
                      join = StrokeJoin.Round,
                    ),
                )
              }
            }
          }

          // Floating Page & Zoom HUD at top-right/bottom-center of canvas
          Row(
            modifier =
              Modifier.align(Alignment.BottomCenter)
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (uiState.pages.size > 1) {
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                tonalElevation = 4.dp,
                shadowElevation = 4.dp,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                  IconButton(
                    onClick = { viewModel.selectPage(uiState.currentPageIndex - 1) },
                    enabled = uiState.currentPageIndex > 0,
                    modifier = Modifier.size(36.dp),
                  ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous page")
                  }
                  Text(
                    text = "${uiState.currentPageIndex + 1} / ${uiState.pages.size}",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 6.dp),
                  )
                  IconButton(
                    onClick = { viewModel.selectPage(uiState.currentPageIndex + 1) },
                    enabled = uiState.currentPageIndex < uiState.pages.lastIndex,
                    modifier = Modifier.size(36.dp),
                  ) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next page")
                  }
                }
              }
            }

            Surface(
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
              tonalElevation = 4.dp,
              shadowElevation = 4.dp,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              ) {
                IconButton(
                  onClick = {
                    val next = (uiState.zoomScale - 0.35f).coerceAtLeast(1f)
                    viewModel.setZoomScale(next)
                    if (next <= 1.01f) panOffset = Offset.Zero
                  },
                  modifier = Modifier.size(36.dp),
                ) {
                  Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", modifier = Modifier.size(18.dp))
                }
                Text(
                  text = "${(uiState.zoomScale * 100).roundToInt()}%",
                  style = MaterialTheme.typography.labelMedium,
                  modifier =
                    Modifier.clickable {
                        viewModel.setZoomScale(1f)
                        panOffset = Offset.Zero
                      }
                      .padding(horizontal = 4.dp),
                )
                IconButton(
                  onClick = { viewModel.setZoomScale(uiState.zoomScale + 0.35f) },
                  modifier = Modifier.size(36.dp),
                ) {
                  Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", modifier = Modifier.size(18.dp))
                }
              }
            }
          }

          // Floating Quick Action Pill when a Text or Image element is selected
          if (selectedText != null) {
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.primary,
              contentColor = Color.White,
              shadowElevation = 8.dp,
              modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp),
            ) {
              Row(
                modifier =
                  Modifier.clickable { showTextEditorId = selectedText.id }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("quick_edit_text_pill"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Edit Selected Text", style = MaterialTheme.typography.labelLarge)
              }
            }
          } else if (selectedImage != null) {
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = CoralInk,
              contentColor = Color.White,
              shadowElevation = 8.dp,
              modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp),
            ) {
              Row(
                modifier =
                  Modifier.clickable { showImagePickerForId = selectedImage.id }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("quick_replace_image_pill"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Replace / Edit Image", style = MaterialTheme.typography.labelLarge)
              }
            }
          }
        }
      }

      if (uiState.isSaving) {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(Color.Black.copy(alpha = 0.35f)),
          contentAlignment = Alignment.Center,
        ) {
          Surface(shape = RoundedCornerShape(20.dp), tonalElevation = 6.dp) {
            Row(
              modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              CircularProgressIndicator(modifier = Modifier.size(24.dp))
              Text("Rebuilding PDF document...", style = MaterialTheme.typography.titleMedium)
            }
          }
        }
      }
    }
  }

  // Sheets
  val editingText = pageTextElements.find { it.id == showTextEditorId }
  if (editingText != null) {
    TextEditorBottomSheet(
      element = editingText,
      onDismiss = { showTextEditorId = null },
      onApply = { text, size, style, color, cover ->
        viewModel.updateTextElement(editingText.id, text, size, style, color, cover)
        showTextEditorId = null
      },
      onDelete = {
        viewModel.deleteTextElement(editingText.id)
        showTextEditorId = null
      },
      onReset = {
        viewModel.resetTextElement(editingText.id)
        showTextEditorId = null
      },
    )
  }

  val editingImage = pageImageElements.find { it.id == showImagePickerForId }
  if (editingImage != null || showInsertImageSheet) {
    ImageEditorBottomSheet(
      targetElement = editingImage,
      onDismiss = {
        showImagePickerForId = null
        showInsertImageSheet = false
      },
      onPickFromGallery = {
        photoPickerLauncher.launch(
          PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
      },
      onPickCuratedDrawable = { resId ->
        viewModel.replaceOrAddImageFromDrawable(resId, editingImage?.id)
        showImagePickerForId = null
        showInsertImageSheet = false
      },
      onRotate90 = editingImage?.let { { viewModel.rotateImageElement(it.id) } },
      onAlphaChange = editingImage?.let { img -> { alpha -> viewModel.updateImageAlpha(img.id, alpha) } },
      onDelete =
        editingImage?.let { img ->
          {
            viewModel.deleteImageElement(img.id)
            showImagePickerForId = null
          }
        },
      onReset =
        editingImage?.let { img ->
          {
            viewModel.resetImageElement(img.id)
            showImagePickerForId = null
          }
        },
    )
  }

  if (showElementsSheet) {
    PageElementsSheet(
      textElements = pageTextElements,
      imageElements = pageImageElements,
      onSelectText = {
        showElementsSheet = false
        viewModel.selectTextElement(it.id)
        showTextEditorId = it.id
      },
      onSelectImage = {
        showElementsSheet = false
        viewModel.selectImageElement(it.id)
        showImagePickerForId = it.id
      },
      onDismiss = { showElementsSheet = false },
    )
  }

  if (showPagesSheet) {
    PagesManagerSheet(
      pages = uiState.pages,
      currentPageIndex = uiState.currentPageIndex,
      onSelectPage = viewModel::selectPage,
      onMutatePage = viewModel::mutatePage,
      onDismiss = { showPagesSheet = false },
    )
  }

  val runExportDevice: () -> Unit = {
    uiState.document?.let { exportPdfLauncher.launch(it.displayName) }
  }

  val runSharePdf: () -> Unit = {
    scope.launch {
      val file = viewModel.prepareShareFile() ?: return@launch
      val uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
      val shareIntent =
        Intent(Intent.ACTION_SEND).apply {
          type = "application/pdf"
          putExtra(Intent.EXTRA_STREAM, uri)
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      context.startActivity(Intent.createChooser(shareIntent, "Share PDF"))
    }
  }

  if (showExportSheet && uiState.document != null) {
    ExportSheet(
      fileName = uiState.document!!.displayName,
      hasUnsavedChanges = uiState.hasUnsavedChanges,
      isAdFree = isAdFree,
      exportPasses = exportPasses,
      onSaveWorkspace = { viewModel.saveToWorkspace() },
      onExportDevice = {
        if (monetizationViewModel.tryConsumeExportPass()) {
          runExportDevice()
        } else {
          pendingExportAction = runExportDevice
          showProGateSheet = true
        }
      },
      onShare = {
        if (monetizationViewModel.tryConsumeExportPass()) {
          runSharePdf()
        } else {
          pendingExportAction = runSharePdf
          showProGateSheet = true
        }
      },
      onOpenProRewards = { showProGateSheet = true },
      onDismiss = { showExportSheet = false },
    )
  }

  if (showProGateSheet) {
    RemoveAdsAndRewardsSheet(
      isAdFree = isAdFree,
      exportPasses = exportPasses,
      adState = adState,
      billingState = billingState,
      title = if (pendingExportAction != null) "Unlock PDF Export" else "Pro & Rewards",
      onBuyRemoveAds = {
        context.findActivity()?.let { monetizationViewModel.buyRemoveAds(it) }
      },
      onRestorePurchases = { monetizationViewModel.restorePurchases() },
      onWatchRewardedAd = {
        context.findActivity()?.let { activity ->
          monetizationViewModel.watchRewardedAd(activity) {
            showProGateSheet = false
            val action = pendingExportAction
            pendingExportAction = null
            if (action != null && monetizationViewModel.tryConsumeExportPass()) {
              action()
            }
          }
        }
      },
      onDismiss = {
        showProGateSheet = false
        pendingExportAction = null
      },
    )
  }
}

@Composable
private fun InteractiveTextOverlay(
  element: PdfTextElement,
  isSelected: Boolean,
  interactive: Boolean,
  showHintOutline: Boolean,
  canvasWidthPx: Float,
  canvasHeightPx: Float,
  ptToPxScale: Float,
  onTap: () -> Unit,
  onDragStart: () -> Unit,
  onMove: (Float, Float) -> Unit,
  onResize: (Float, Float) -> Unit,
) {
  val density = LocalDensity.current
  val xPx = element.normX * canvasWidthPx
  val yPx = element.normY * canvasHeightPx
  val wPx = element.normWidth * canvasWidthPx
  val hPx = element.normHeight * canvasHeightPx

  val borderColor =
    when {
      isSelected -> DeepCobalt
      element.isModified -> CoralInk.copy(alpha = 0.85f)
      showHintOutline -> DeepCobalt.copy(alpha = 0.25f)
      else -> Color.Transparent
    }

  Box(
    modifier =
      Modifier.offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
        .size(
          width = with(density) { wPx.toDp() },
          height = with(density) { hPx.toDp() },
        )
        .background(
          if (isSelected) DeepCobalt.copy(alpha = 0.08f)
          else Color.Transparent
        )
        .border(
          width = if (isSelected) 1.5.dp else 0.75.dp,
          color = borderColor,
          shape = RoundedCornerShape(2.dp),
        )
        .then(
          if (interactive) {
            Modifier.pointerInput(element.id) {
              detectTapGestures(onTap = { onTap() })
            }
          } else Modifier
        )
        .then(
          if (interactive && isSelected) {
            Modifier.pointerInput(element.id, "drag") {
              detectDragGestures(
                onDragStart = { onDragStart() },
                onDrag = { change, dragAmount ->
                  change.consume()
                  onMove(dragAmount.x, dragAmount.y)
                },
              )
            }
          } else Modifier
        )
  ) {
    if (!element.isOriginal || element.isModified) {
      val composeFontFamily =
        when (element.fontStyle) {
          PdfFontStyle.SANS, PdfFontStyle.SANS_BOLD -> PlusJakartaFamily
          PdfFontStyle.SERIF, PdfFontStyle.SERIF_BOLD -> PlayfairDisplayFamily
          PdfFontStyle.MONO -> JetBrainsMonoFamily
        }
      val weight =
        when (element.fontStyle) {
          PdfFontStyle.SANS_BOLD, PdfFontStyle.SERIF_BOLD -> FontWeight.Bold
          else -> FontWeight.Normal
        }
      val fontSizeSp = with(density) { (element.fontSizePt * ptToPxScale).toSp() }
      Text(
        text = element.text,
        style =
          TextStyle(
            fontFamily = composeFontFamily,
            fontWeight = weight,
            fontSize = fontSizeSp,
            lineHeight = fontSizeSp * 1.22f,
            color = Color(element.textColorArgb),
          ),
        modifier = Modifier.fillMaxSize(),
      )
    }

    if (isSelected) {
      Box(
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .size(16.dp)
            .clip(CircleShape)
            .background(DeepCobalt)
            .border(2.dp, Color.White, CircleShape)
            .pointerInput(element.id, "resize") {
              detectDragGestures(
                onDragStart = { onDragStart() },
                onDrag = { change, dragAmount ->
                  change.consume()
                  onResize(dragAmount.x, dragAmount.y)
                },
              )
            }
      )
    }
  }
}

@Composable
private fun InteractiveImageOverlay(
  element: PdfImageElement,
  isSelected: Boolean,
  interactive: Boolean,
  showHintOutline: Boolean,
  canvasWidthPx: Float,
  canvasHeightPx: Float,
  onTap: () -> Unit,
  onDragStart: () -> Unit,
  onMove: (Float, Float) -> Unit,
  onResize: (Float, Float) -> Unit,
) {
  val density = LocalDensity.current
  val xPx = element.normX * canvasWidthPx
  val yPx = element.normY * canvasHeightPx
  val wPx = element.normWidth * canvasWidthPx
  val hPx = element.normHeight * canvasHeightPx

  val shouldDrawBitmap =
    !element.isOriginal ||
      element.isReplaced ||
      element.isMovedOrResized ||
      element.rotationDegrees != 0 ||
      element.alpha < 0.99f

  val borderColor =
    when {
      isSelected -> CoralInk
      element.isReplaced -> EmeraldAccent
      showHintOutline -> CoralInk.copy(alpha = 0.4f)
      else -> Color.Transparent
    }

  Box(
    modifier =
      Modifier.offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
        .size(
          width = with(density) { wPx.toDp() },
          height = with(density) { hPx.toDp() },
        )
        .border(
          width = if (isSelected) 2.dp else 1.dp,
          color = borderColor,
          shape = RoundedCornerShape(3.dp),
        )
        .then(
          if (interactive) {
            Modifier.pointerInput(element.id) {
              detectTapGestures(onTap = { onTap() })
            }
          } else Modifier
        )
        .then(
          if (interactive && isSelected) {
            Modifier.pointerInput(element.id, "drag") {
              detectDragGestures(
                onDragStart = { onDragStart() },
                onDrag = { change, dragAmount ->
                  change.consume()
                  onMove(dragAmount.x, dragAmount.y)
                },
              )
            }
          } else Modifier
        )
  ) {
    if (shouldDrawBitmap) {
      val bmp = element.replacementBitmap ?: element.displayBitmap
      if (bmp != null && !bmp.isRecycled) {
        Image(
          bitmap = bmp.asImageBitmap(),
          contentDescription = "Editable PDF image",
          contentScale = ContentScale.FillBounds,
          modifier =
            Modifier.fillMaxSize()
              .alpha(element.alpha)
              .graphicsLayer { rotationZ = element.rotationDegrees.toFloat() },
        )
      }
    }

    if (isSelected) {
      Box(
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .size(18.dp)
            .clip(CircleShape)
            .background(CoralInk)
            .border(2.dp, Color.White, CircleShape)
            .pointerInput(element.id, "resize") {
              detectDragGestures(
                onDragStart = { onDragStart() },
                onDrag = { change, dragAmount ->
                  change.consume()
                  onResize(dragAmount.x, dragAmount.y)
                },
              )
            }
      )
    }
  }
}

@Composable
private fun EditorTopBar(
  title: String,
  hasUnsavedChanges: Boolean,
  canUndo: Boolean,
  canRedo: Boolean,
  elementCount: Int,
  onBack: () -> Unit,
  onUndo: () -> Unit,
  onRedo: () -> Unit,
  onOpenElements: () -> Unit,
  onOpenExport: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("editor_back_button"),
      ) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to documents")
      }

      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (hasUnsavedChanges) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(CoralInk))
          }
        }
        Text(
          text = "$elementCount editable items",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      IconButton(
        onClick = onUndo,
        enabled = canUndo,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("undo_button"),
      ) {
        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
      }

      IconButton(
        onClick = onRedo,
        enabled = canRedo,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("redo_button"),
      ) {
        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
      }

      IconButton(
        onClick = onOpenElements,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("elements_inspector_button"),
      ) {
        Icon(Icons.Outlined.Layers, contentDescription = "Inspect page text and images")
      }

      FilledTonalIconButton(
        onClick = onOpenExport,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("open_export_button"),
      ) {
        Icon(Icons.Rounded.SaveAlt, contentDescription = "Save and export PDF")
      }
    }
  }
}

@Composable
private fun EditorBottomToolbar(
  activeMode: EditorToolMode,
  inkColorArgb: Int,
  onSelectMode: (EditorToolMode) -> Unit,
  onAddText: () -> Unit,
  onAddImage: () -> Unit,
  onSelectInkColor: (Int) -> Unit,
  onOpenPages: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 6.dp,
    shadowElevation = 8.dp,
    modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
  ) {
    Column {
      // Contextual sub-bar for Text / Image / Ink
      if (activeMode == EditorToolMode.TEXT) {
        ContextualActionBanner(
          hint = "Tap any PDF text block to edit, or add new text",
          buttonLabel = "Add Text",
          onClick = onAddText,
          testTag = "add_text_button",
        )
      } else if (activeMode == EditorToolMode.IMAGE) {
        ContextualActionBanner(
          hint = "Tap any PDF photo to replace, or insert a new photo",
          buttonLabel = "Add Image",
          onClick = onAddImage,
          testTag = "add_image_button",
        )
      } else if (activeMode == EditorToolMode.INK) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(MaterialTheme.colorScheme.surfaceVariant)
              .padding(horizontal = 16.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("Draw Ink Color", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
              0xFFF05D43.toInt(),
              0xFF1D4ED8.toInt(),
              0xFF0F172A.toInt(),
              0xFF10B981.toInt(),
              0xFFF59E0B.toInt(),
            ).forEach { argb ->
              val selected = inkColorArgb == argb
              Box(
                modifier =
                  Modifier.size(28.dp)
                    .clip(CircleShape)
                    .background(Color(argb))
                    .border(
                      width = if (selected) 3.dp else 1.dp,
                      color = if (selected) Color.White else Color.Transparent,
                      shape = CircleShape,
                    )
                    .clickable { onSelectInkColor(argb) }
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ToolBarButton(
          icon = Icons.Rounded.NearMe,
          label = "Select",
          selected = activeMode == EditorToolMode.SELECT,
          onClick = { onSelectMode(EditorToolMode.SELECT) },
          tag = "tool_select",
        )
        ToolBarButton(
          icon = Icons.Rounded.TextFields,
          label = "Text",
          selected = activeMode == EditorToolMode.TEXT,
          onClick = { onSelectMode(EditorToolMode.TEXT) },
          tag = "tool_text",
        )
        ToolBarButton(
          icon = Icons.Rounded.Image,
          label = "Images",
          selected = activeMode == EditorToolMode.IMAGE,
          onClick = { onSelectMode(EditorToolMode.IMAGE) },
          tag = "tool_image",
        )
        ToolBarButton(
          icon = Icons.Rounded.Draw,
          label = "Ink",
          selected = activeMode == EditorToolMode.INK,
          onClick = { onSelectMode(EditorToolMode.INK) },
          tag = "tool_ink",
        )
        ToolBarButton(
          icon = Icons.Outlined.PanTool,
          label = "Zoom",
          selected = activeMode == EditorToolMode.PAN,
          onClick = { onSelectMode(EditorToolMode.PAN) },
          tag = "tool_pan",
        )
        ToolBarButton(
          icon = Icons.Outlined.AutoAwesomeMotion,
          label = "Pages",
          selected = false,
          onClick = onOpenPages,
          tag = "tool_pages",
        )
      }
    }
  }
}

@Composable
private fun ContextualActionBanner(
  hint: String,
  buttonLabel: String,
  onClick: () -> Unit,
  testTag: String,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceVariant)
        .padding(horizontal = 16.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = hint,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f).padding(end = 10.dp),
    )
    Surface(
      shape = RoundedCornerShape(999.dp),
      color = MaterialTheme.colorScheme.primary,
      contentColor = Color.White,
      modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(onClick = onClick).testTag(testTag),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Text(buttonLabel, style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@Composable
private fun ToolBarButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  tag: String,
) {
  val bg =
    if (selected) MaterialTheme.colorScheme.primaryContainer
    else Color.Transparent
  val fg =
    if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurfaceVariant

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(3.dp),
    modifier =
      Modifier.clip(RoundedCornerShape(14.dp))
        .background(bg)
        .clickable(onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 6.dp)
        .minimumInteractiveComponentSize()
        .testTag(tag),
  ) {
    Icon(imageVector = icon, contentDescription = label, tint = fg, modifier = Modifier.size(20.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = fg,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
    )
  }
}
