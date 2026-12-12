package com.example.model

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import com.example.R

data class PdfDocumentRecord(
  val id: String,
  val displayName: String,
  val filePath: String,
  val pageCount: Int,
  val fileSizeBytes: Long,
  val lastModifiedMillis: Long,
  val thumbnailPath: String? = null,
  val isSample: Boolean = false,
)

enum class PdfFontStyle(val label: String) {
  SANS("Sans"),
  SANS_BOLD("Sans Bold"),
  SERIF("Serif"),
  SERIF_BOLD("Serif Bold"),
  MONO("Mono"),
}

data class PdfPageMeta(
  val pageIndex: Int,
  val widthPt: Float,
  val heightPt: Float,
)

data class PdfTextElement(
  val id: String,
  val pageIndex: Int,
  val originalText: String,
  val text: String,
  val normX: Float,
  val normY: Float,
  val normWidth: Float,
  val normHeight: Float,
  val origNormX: Float,
  val origNormY: Float,
  val origNormWidth: Float,
  val origNormHeight: Float,
  val fontSizePt: Float,
  val textColorArgb: Int = 0xFF0F172A.toInt(),
  val coverColorArgb: Int? = 0xFFFFFFFF.toInt(),
  val fontStyle: PdfFontStyle = PdfFontStyle.SANS,
  val isOriginal: Boolean = true,
  val isDeleted: Boolean = false,
  val isModified: Boolean = false,
)

data class PdfImageElement(
  val id: String,
  val pageIndex: Int,
  val xObjectName: String?,
  val normX: Float,
  val normY: Float,
  val normWidth: Float,
  val normHeight: Float,
  val origNormX: Float,
  val origNormY: Float,
  val origNormWidth: Float,
  val origNormHeight: Float,
  val displayBitmap: Bitmap? = null,
  val replacementBitmap: Bitmap? = null,
  val rotationDegrees: Int = 0,
  val alpha: Float = 1f,
  val isOriginal: Boolean = true,
  val isDeleted: Boolean = false,
  val isReplaced: Boolean = false,
  val isMovedOrResized: Boolean = false,
  val coverColorArgb: Int = 0xFFFFFFFF.toInt(),
)

data class NormalizedPoint(val x: Float, val y: Float)

data class PdfInkStroke(
  val id: String,
  val pageIndex: Int,
  val points: List<NormalizedPoint>,
  val colorArgb: Int = 0xFFF05D43.toInt(),
  val strokeWidthPt: Float = 3f,
  val alpha: Float = 1f,
)

enum class EditorToolMode(val label: String) {
  SELECT("Select"),
  TEXT("Text"),
  IMAGE("Image"),
  INK("Ink"),
  PAN("Pan"),
}

enum class SelectedElementType {
  TEXT,
  IMAGE,
}

data class CuratedStockImage(
  val id: String,
  val title: String,
  val category: String,
  @DrawableRes val drawableRes: Int,
)

object CuratedGallery {
  val items: List<CuratedStockImage> =
    listOf(
      CuratedStockImage(
        id = "arch",
        title = "Concrete Geometry",
        category = "Architecture",
        drawableRes = R.drawable.img_stock_architecture_1796918970215,
      ),
      CuratedStockImage(
        id = "botanical",
        title = "Eucalyptus & Travertine",
        category = "Minimalist",
        drawableRes = R.drawable.img_stock_botanical_1796918970160,
      ),
      CuratedStockImage(
        id = "studio",
        title = "Indigo Glass Planes",
        category = "Editorial",
        drawableRes = R.drawable.img_splash_studio_1796918967571,
      ),
    )
}
