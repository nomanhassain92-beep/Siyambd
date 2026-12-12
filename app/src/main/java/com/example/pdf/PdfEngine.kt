package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.example.R
import com.example.model.PdfFontStyle
import com.example.model.PdfImageElement
import com.example.model.PdfInkStroke
import com.example.model.PdfPageMeta
import com.example.model.PdfTextElement
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.contentstream.PDFStreamEngine
import com.tom_roush.pdfbox.contentstream.operator.DrawObject
import com.tom_roush.pdfbox.contentstream.operator.Operator
import com.tom_roush.pdfbox.contentstream.operator.state.Concatenate
import com.tom_roush.pdfbox.contentstream.operator.state.Restore
import com.tom_roush.pdfbox.contentstream.operator.state.Save
import com.tom_roush.pdfbox.contentstream.operator.state.SetGraphicsStateParameters
import com.tom_roush.pdfbox.contentstream.operator.state.SetMatrix
import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDFont
import com.tom_roush.pdfbox.pdmodel.font.PDType0Font
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.PDXObject
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ExtractedDocument(
  val pages: List<PdfPageMeta>,
  val textElements: List<PdfTextElement>,
  val imageElements: List<PdfImageElement>,
)

object PdfEngine {

  @Volatile private var initialized = false

  fun ensureInitialized(context: Context) {
    if (!initialized) {
      synchronized(this) {
        if (!initialized) {
          PDFBoxResourceLoader.init(context.applicationContext)
          initialized = true
        }
      }
    }
  }

  suspend fun createSamplePortfolioPdf(context: Context, targetFile: File): Boolean =
    withContext(Dispatchers.IO) {
      ensureInitialized(context)
      runCatching {
          PDDocument().use { doc ->
            val sansFont = loadFontSafe(doc, context, R.font.plus_jakarta_sans, PDType1Font.HELVETICA)
            val serifFont = loadFontSafe(doc, context, R.font.playfair_display, PDType1Font.TIMES_BOLD)
            val monoFont = loadFontSafe(doc, context, R.font.jetbrains_mono, PDType1Font.COURIER)

            // --- PAGE 1: Architectural Studio Brief ---
            val page1 = PDPage(PDRectangle.A4)
            doc.addPage(page1)
            val w = page1.mediaBox.width
            val h = page1.mediaBox.height

            val archBmp =
              decodeSampledResourceBitmap(
                context,
                R.drawable.img_stock_architecture_1796918970215,
                900,
              )
            val archPdfImg = JPEGFactory.createFromImage(doc, archBmp, 0.88f)
            archBmp.recycle()

            PDPageContentStream(doc, page1).use { cs ->
              // Header accent strip
              cs.setNonStrokingColor(15, 23, 42)
              cs.addRect(0f, h - 108f, w, 108f)
              cs.fill()

              cs.setNonStrokingColor(240, 93, 67)
              cs.addRect(44f, h - 112f, 84f, 4f)
              cs.fill()

              drawSingleLine(cs, monoFont, 9.5f, 44f, h - 38f, 0xFF93C5FD.toInt(), "ATELIER NORDIC  /  PROJECT BRIEF #2026-04")
              drawSingleLine(cs, serifFont, 26f, 44f, h - 72f, 0xFFFFFFFF.toInt(), "Pavilion Terrace Renovation")
              drawSingleLine(cs, sansFont, 10.5f, 44f, h - 92f, 0xFFCBD5E1.toInt(), "Prepared for Elena Vance  |  Zürich Architectural Studio")

              // Embedded hero photo
              cs.drawImage(archPdfImg, 44f, h - 350f, w - 88f, 214f)

              // Body copy
              drawSingleLine(cs, sansFont, 14f, 44f, h - 384f, 0xFF0F172A.toInt(), "01. Design Direction & Materiality")
              drawSingleLine(cs, sansFont, 10.5f, 44f, h - 406f, 0xFF334155.toInt(), "The pavilion introduces cantilevered architectural concrete planes")
              drawSingleLine(cs, sansFont, 10.5f, 44f, h - 422f, 0xFF334155.toInt(), "paired with low-iron floor-to-ceiling glazing and travertine floors.")
              drawSingleLine(cs, sansFont, 10.5f, 44f, h - 438f, 0xFF334155.toInt(), "Tap any text line or photo inside this PDF to edit or replace it.")

              // Summary card box
              cs.setNonStrokingColor(241, 245, 249)
              cs.addRect(44f, h - 595f, w - 88f, 130f)
              cs.fill()

              drawSingleLine(cs, monoFont, 9.5f, 60f, h - 488f, 0xFF1D4ED8.toInt(), "BUDGET ALLOCATION SUMMARY")
              drawSingleLine(cs, sansFont, 11f, 60f, h - 515f, 0xFF0F172A.toInt(), "Structural Concrete & Glazing Package")
              drawSingleLine(cs, monoFont, 11f, w - 140f, h - 515f, 0xFF0F172A.toInt(), "$148,500")
              drawSingleLine(cs, sansFont, 11f, 60f, h - 540f, 0xFF0F172A.toInt(), "Custom Millwork & Lighting Fixtures")
              drawSingleLine(cs, monoFont, 11f, w - 140f, h - 540f, 0xFF0F172A.toInt(), "$64,200")
              drawSingleLine(cs, sansFont, 12f, 60f, h - 572f, 0xFFF05D43.toInt(), "Total Phase I Estimate")
              drawSingleLine(cs, monoFont, 12f, w - 140f, h - 572f, 0xFFF05D43.toInt(), "$212,700")

              drawSingleLine(cs, monoFont, 9f, 44f, 42f, 0xFF64748B.toInt(), "Folio PDF Studio Sample  •  Page 1 of 2")
            }

            // --- PAGE 2: Interior Palette ---
            val page2 = PDPage(PDRectangle.A4)
            doc.addPage(page2)
            val botBmp =
              decodeSampledResourceBitmap(
                context,
                R.drawable.img_stock_botanical_1796918970160,
                900,
              )
            val botPdfImg = JPEGFactory.createFromImage(doc, botBmp, 0.88f)
            botBmp.recycle()

            PDPageContentStream(doc, page2).use { cs ->
              drawSingleLine(cs, monoFont, 9.5f, 44f, h - 56f, 0xFF1D4ED8.toInt(), "SECTION 02  /  INTERIOR ATMOSPHERE")
              drawSingleLine(cs, serifFont, 24f, 44f, h - 88f, 0xFF0F172A.toInt(), "Natural Stone & Soft Daylight")
              cs.drawImage(botPdfImg, 44f, h - 380f, w - 88f, 260f)

              drawSingleLine(cs, sansFont, 12f, 44f, h - 418f, 0xFF0F172A.toInt(), "Client Notes & Sign-Off")
              drawSingleLine(cs, sansFont, 10.5f, 44f, h - 440f, 0xFF334155.toInt(), "Honed travertine ledges and muted eucalyptus greenery anchor the")
              drawSingleLine(cs, sansFont, 10.5f, 44f, h - 456f, 0xFF334155.toInt(), "entry gallery. Replace this photo or edit notes before exporting.")
              drawSingleLine(cs, monoFont, 9f, 44f, 42f, 0xFF64748B.toInt(), "Folio PDF Studio Sample  •  Page 2 of 2")
            }

            targetFile.parentFile?.mkdirs()
            doc.save(targetFile)
          }
          true
        }
        .getOrElse { false }
    }

  suspend fun createBlankPdf(context: Context, targetFile: File): Boolean =
    withContext(Dispatchers.IO) {
      ensureInitialized(context)
      runCatching {
          PDDocument().use { doc ->
            val page = PDPage(PDRectangle.A4)
            doc.addPage(page)
            targetFile.parentFile?.mkdirs()
            doc.save(targetFile)
          }
          true
        }
        .getOrElse { false }
    }

  suspend fun importPdfFromUri(context: Context, uri: Uri, destFile: File): Boolean =
    withContext(Dispatchers.IO) {
      runCatching {
          destFile.parentFile?.mkdirs()
          context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output -> input.copyTo(output) }
          } ?: return@withContext false
          true
        }
        .getOrElse { false }
    }

  suspend fun getPageCount(file: File): Int =
    withContext(Dispatchers.IO) {
      runCatching {
          ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer -> renderer.pageCount }
          }
        }
        .getOrElse { 0 }
    }

  suspend fun renderPageBitmap(file: File, pageIndex: Int, targetWidthPx: Int): Bitmap? =
    withContext(Dispatchers.IO) {
      runCatching {
          ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
              if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withContext null
              renderer.openPage(pageIndex).use { page ->
                val safeWidth = targetWidthPx.coerceIn(240, 2200)
                val aspect = page.height.toFloat() / max(1, page.width)
                val targetHeight = (safeWidth * aspect).toInt().coerceAtLeast(1)
                val bitmap = Bitmap.createBitmap(safeWidth, targetHeight, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                canvas.drawColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap
              }
            }
          }
        }
        .getOrNull()
    }

  suspend fun extractDocumentStructure(context: Context, file: File): ExtractedDocument =
    withContext(Dispatchers.IO) {
      ensureInitialized(context)
      val pagesMeta = mutableListOf<PdfPageMeta>()
      val textElements = mutableListOf<PdfTextElement>()
      val imageElements = mutableListOf<PdfImageElement>()

      runCatching {
        PDDocument.load(file).use { doc ->
          val total = doc.numberOfPages
          for (i in 0 until total) {
            val page = doc.getPage(i)
            val crop = page.cropBox ?: page.mediaBox
            val pageW = max(1f, crop.width)
            val pageH = max(1f, crop.height)
            pagesMeta.add(PdfPageMeta(pageIndex = i, widthPt = pageW, heightPt = pageH))

            // 1. Extract structured text lines
            val textExtractor = StructuredTextExtractor(i, pageW, pageH)
            textExtractor.startPage = i + 1
            textExtractor.endPage = i + 1
            textExtractor.getText(doc)
            textElements.addAll(textExtractor.buildTextElements())

            // 2. Extract embedded images & exact bounding boxes
            val imgExtractor = ImageBoundsExtractor(i, crop)
            imgExtractor.processPage(page)
            imageElements.addAll(imgExtractor.extractedImages)
          }
        }
      }

      ExtractedDocument(pagesMeta, textElements, imageElements)
    }

  suspend fun saveEditedPdf(
    context: Context,
    sourceFile: File,
    outputFile: File,
    textElements: List<PdfTextElement>,
    imageElements: List<PdfImageElement>,
    inkStrokes: List<PdfInkStroke>,
  ): Boolean =
    withContext(Dispatchers.IO) {
      ensureInitialized(context)
      runCatching {
          val tempOut = File(outputFile.parentFile, "${outputFile.name}.tmp")
          PDDocument.load(sourceFile).use { doc ->
            val sansFont = loadFontSafe(doc, context, R.font.plus_jakarta_sans, PDType1Font.HELVETICA)
            val sansBoldFont = PDType1Font.HELVETICA_BOLD
            val serifFont = loadFontSafe(doc, context, R.font.playfair_display, PDType1Font.TIMES_ROMAN)
            val serifBoldFont = PDType1Font.TIMES_BOLD
            val monoFont = loadFontSafe(doc, context, R.font.jetbrains_mono, PDType1Font.COURIER)

            val pageCount = doc.numberOfPages
            for (pageIndex in 0 until pageCount) {
              val page = doc.getPage(pageIndex)
              val crop = page.cropBox ?: page.mediaBox
              val pageW = max(1f, crop.width)
              val pageH = max(1f, crop.height)

              val pageTexts = textElements.filter { it.pageIndex == pageIndex }
              val pageImages = imageElements.filter { it.pageIndex == pageIndex }
              val pageStrokes = inkStrokes.filter { it.pageIndex == pageIndex }

              // Count occurrences of each XObject name on this page
              val xObjCount =
                pageImages.mapNotNull { it.xObjectName }.groupingBy { it }.eachCount()

              // Step 1: In-place XObject swap for replaced original images that were not moved/resized/rotated
              val handledInPlaceIds = mutableSetOf<String>()
              val resources = page.resources
              if (resources != null) {
                for (img in pageImages) {
                  val xName = img.xObjectName
                  val repBmp = img.replacementBitmap
                  val canSwapInPlace =
                    img.isOriginal &&
                      !img.isDeleted &&
                      img.isReplaced &&
                      !img.isMovedOrResized &&
                      img.rotationDegrees == 0 &&
                      img.alpha >= 0.99f &&
                      xName != null &&
                      (xObjCount[xName] ?: 0) == 1 &&
                      repBmp != null
                  if (canSwapInPlace && repBmp != null && xName != null) {
                    val prepared = downscaleBitmapIfNeeded(repBmp, 1600)
                    val pdImg = LosslessFactory.createFromImage(doc, prepared)
                    if (prepared !== repBmp) prepared.recycle()
                    resources.put(COSName.getPDFName(xName), pdImg)
                    handledInPlaceIds.add(img.id)
                  }
                }
              }

              val needsStreamEdits =
                pageTexts.any { !it.isOriginal || it.isModified || it.isDeleted } ||
                  pageImages.any {
                    it.id !in handledInPlaceIds &&
                      (!it.isOriginal || it.isDeleted || it.isReplaced || it.isMovedOrResized || it.rotationDegrees != 0 || it.alpha < 0.99f)
                  } ||
                  pageStrokes.isNotEmpty()

              if (needsStreamEdits) {
                PDPageContentStream(
                    doc,
                    page,
                    PDPageContentStream.AppendMode.APPEND,
                    true,
                    true,
                  )
                  .use { cs ->
                    // A. Mask & redraw modified / deleted / moved / rotated images
                    for (img in pageImages) {
                      if (img.id in handledInPlaceIds) continue
                      val changed =
                        !img.isOriginal ||
                          img.isDeleted ||
                          img.isReplaced ||
                          img.isMovedOrResized ||
                          img.rotationDegrees != 0 ||
                          img.alpha < 0.99f
                      if (!changed) continue

                      // Cover original region if original image was modified, moved, or deleted
                      if (img.isOriginal) {
                        val origX = crop.lowerLeftX + img.origNormX * pageW
                        val origW = img.origNormWidth * pageW
                        val origH = img.origNormHeight * pageH
                        val origY = crop.lowerLeftY + (1f - (img.origNormY + img.origNormHeight)) * pageH
                        setRgbColor(cs, img.coverColorArgb)
                        cs.addRect(origX - 1f, origY - 1f, origW + 2f, origH + 2f)
                        cs.fill()
                      }

                      if (!img.isDeleted) {
                        val activeBmp = img.replacementBitmap ?: img.displayBitmap
                        if (activeBmp != null && !activeBmp.isRecycled) {
                          val rotated = rotateBitmapIfNeeded(activeBmp, img.rotationDegrees)
                          val scaled = downscaleBitmapIfNeeded(rotated, 1600)
                          val pdImg = LosslessFactory.createFromImage(doc, scaled)
                          if (scaled !== rotated && scaled !== activeBmp) scaled.recycle()
                          if (rotated !== activeBmp) rotated.recycle()

                          val drawX = crop.lowerLeftX + img.normX * pageW
                          val drawW = (img.normWidth * pageW).coerceAtLeast(4f)
                          val drawH = (img.normHeight * pageH).coerceAtLeast(4f)
                          val drawY = crop.lowerLeftY + (1f - (img.normY + img.normHeight)) * pageH

                          if (img.alpha < 0.99f) {
                            cs.saveGraphicsState()
                            val gs = PDExtendedGraphicsState()
                            gs.nonStrokingAlphaConstant = img.alpha.coerceIn(0.05f, 1f)
                            cs.setGraphicsStateParameters(gs)
                            cs.drawImage(pdImg, drawX, drawY, drawW, drawH)
                            cs.restoreGraphicsState()
                          } else {
                            cs.drawImage(pdImg, drawX, drawY, drawW, drawH)
                          }
                        }
                      }
                    }

                    // B. Mask & draw modified / deleted / added text elements
                    for (txt in pageTexts) {
                      if (txt.isOriginal && !txt.isModified && !txt.isDeleted) continue

                      // Mask original bounding box
                      if (txt.isOriginal && txt.coverColorArgb != null) {
                        val maskX = crop.lowerLeftX + txt.origNormX * pageW - 2f
                        val maskW = txt.origNormWidth * pageW + 4f
                        val maskH = txt.origNormHeight * pageH + 4f
                        val maskY = crop.lowerLeftY + (1f - (txt.origNormY + txt.origNormHeight)) * pageH - 2f
                        setRgbColor(cs, txt.coverColorArgb)
                        cs.addRect(maskX, maskY, maskW, maskH)
                        cs.fill()
                      }

                      if (!txt.isDeleted && txt.text.isNotBlank()) {
                        val chosenFont =
                          when (txt.fontStyle) {
                            PdfFontStyle.SANS -> sansFont
                            PdfFontStyle.SANS_BOLD -> sansBoldFont
                            PdfFontStyle.SERIF -> serifFont
                            PdfFontStyle.SERIF_BOLD -> serifBoldFont
                            PdfFontStyle.MONO -> monoFont
                          }
                        val boxX = crop.lowerLeftX + txt.normX * pageW
                        val boxMaxW = (txt.normWidth * pageW).coerceAtLeast(36f)
                        val fontSize = txt.fontSizePt.coerceIn(6f, 96f)
                        val lineHeight = fontSize * 1.25f
                        var currentBaselineY =
                          crop.lowerLeftY + (1f - txt.normY) * pageH - fontSize * 0.85f

                        val lines = wrapTextForWidth(txt.text, chosenFont, fontSize, boxMaxW)
                        for (line in lines) {
                          drawSingleLine(
                            cs = cs,
                            primaryFont = chosenFont,
                            fontSize = fontSize,
                            x = boxX,
                            y = currentBaselineY,
                            colorArgb = txt.textColorArgb,
                            rawText = line,
                          )
                          currentBaselineY -= lineHeight
                        }
                      }
                    }

                    // C. Draw freehand ink strokes
                    for (stroke in pageStrokes) {
                      if (stroke.points.size < 2) continue
                      cs.saveGraphicsState()
                      if (stroke.alpha < 0.99f) {
                        val gs = PDExtendedGraphicsState()
                        gs.strokingAlphaConstant = stroke.alpha.coerceIn(0.1f, 1f)
                        cs.setGraphicsStateParameters(gs)
                      }
                      setStrokeRgbColor(cs, stroke.colorArgb)
                      cs.setLineWidth(stroke.strokeWidthPt.coerceIn(0.5f, 24f))
                      cs.setLineCapStyle(1)
                      cs.setLineJoinStyle(1)

                      val p0 = stroke.points.first()
                      cs.moveTo(
                        crop.lowerLeftX + p0.x * pageW,
                        crop.lowerLeftY + (1f - p0.y) * pageH,
                      )
                      for (idx in 1 until stroke.points.size) {
                        val pt = stroke.points[idx]
                        cs.lineTo(
                          crop.lowerLeftX + pt.x * pageW,
                          crop.lowerLeftY + (1f - pt.y) * pageH,
                        )
                      }
                      cs.stroke()
                      cs.restoreGraphicsState()
                    }
                  }
              }
            }

            tempOut.parentFile?.mkdirs()
            doc.save(tempOut)
          }

          if (outputFile.exists()) outputFile.delete()
          tempOut.renameTo(outputFile)
        }
        .getOrElse { false }
    }

  suspend fun mutatePageStructure(
    context: Context,
    file: File,
    action: PageStructureAction,
  ): Boolean =
    withContext(Dispatchers.IO) {
      ensureInitialized(context)
      runCatching {
          val tempOut = File(file.parentFile, "${file.name}.page.tmp")
          PDDocument.load(file).use { doc ->
            when (action) {
              is PageStructureAction.AddBlankAfter -> {
                val refBox =
                  if (doc.numberOfPages > 0) doc.getPage(action.pageIndex.coerceIn(0, doc.numberOfPages - 1)).mediaBox
                  else PDRectangle.A4
                val newPage = PDPage(refBox)
                if (action.pageIndex + 1 >= doc.numberOfPages) {
                  doc.addPage(newPage)
                } else {
                  doc.pages.insertAfter(newPage, doc.getPage(action.pageIndex))
                }
              }
              is PageStructureAction.RotatePage -> {
                if (action.pageIndex in 0 until doc.numberOfPages) {
                  val page = doc.getPage(action.pageIndex)
                  page.rotation = (page.rotation + 90) % 360
                }
              }
              is PageStructureAction.DeletePage -> {
                if (doc.numberOfPages > 1 && action.pageIndex in 0 until doc.numberOfPages) {
                  doc.removePage(action.pageIndex)
                }
              }
            }
            doc.save(tempOut)
          }
          if (file.exists()) file.delete()
          tempOut.renameTo(file)
        }
        .getOrElse { false }
    }

  sealed class PageStructureAction {
    data class AddBlankAfter(val pageIndex: Int) : PageStructureAction()
    data class RotatePage(val pageIndex: Int) : PageStructureAction()
    data class DeletePage(val pageIndex: Int) : PageStructureAction()
  }

  private fun loadFontSafe(
    doc: PDDocument,
    context: Context,
    fontRes: Int,
    fallback: PDFont,
  ): PDFont {
    return runCatching {
      context.resources.openRawResource(fontRes).use { stream ->
        PDType0Font.load(doc, stream)
      }
    }.getOrElse { fallback }
  }

  private fun drawSingleLine(
    cs: PDPageContentStream,
    primaryFont: PDFont,
    fontSize: Float,
    x: Float,
    y: Float,
    colorArgb: Int,
    rawText: String,
  ) {
    val clean = rawText.replace("\r", "").replace("\n", " ").replace("\t", "  ")
    if (clean.isEmpty()) return
    setRgbColor(cs, colorArgb)
    cs.beginText()
    cs.newLineAtOffset(x, y)
    try {
      cs.setFont(primaryFont, fontSize)
      cs.showText(clean)
    } catch (_: Exception) {
      try {
        cs.setFont(PDType1Font.HELVETICA, fontSize)
        val asciiSafe = clean.map { if (it.code in 32..126) it else '?' }.joinToString("")
        cs.showText(asciiSafe)
      } catch (_: Exception) {
        // Ignore unencodable characters rather than crashing export
      }
    }
    cs.endText()
  }

  private fun wrapTextForWidth(
    text: String,
    font: PDFont,
    fontSize: Float,
    maxWidthPt: Float,
  ): List<String> {
    val result = mutableListOf<String>()
    val paragraphs = text.replace("\r", "").split("\n")
    for (paragraph in paragraphs) {
      if (paragraph.isBlank()) {
        result.add("")
        continue
      }
      val words = paragraph.split(" ")
      var currentLine = ""
      for (word in words) {
        val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
        val width = measureTextWidthSafe(font, fontSize, candidate)
        if (width <= maxWidthPt || currentLine.isEmpty()) {
          currentLine = candidate
        } else {
          result.add(currentLine)
          currentLine = word
        }
      }
      if (currentLine.isNotEmpty()) {
        result.add(currentLine)
      }
    }
    return result
  }

  private fun measureTextWidthSafe(font: PDFont, fontSize: Float, text: String): Float {
    return runCatching { font.getStringWidth(text) / 1000f * fontSize }
      .getOrElse { text.length * fontSize * 0.55f }
  }

  private fun setRgbColor(cs: PDPageContentStream, argb: Int) {
    val r = ((argb shr 16) and 0xFF)
    val g = ((argb shr 8) and 0xFF)
    val b = (argb and 0xFF)
    cs.setNonStrokingColor(r, g, b)
  }

  private fun setStrokeRgbColor(cs: PDPageContentStream, argb: Int) {
    val r = ((argb shr 16) and 0xFF)
    val g = ((argb shr 8) and 0xFF)
    val b = (argb and 0xFF)
    cs.setStrokingColor(r, g, b)
  }

  fun decodeSampledResourceBitmap(context: Context, resId: Int, maxDim: Int): Bitmap {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeResource(context.resources, resId, opts)
    var sampleSize = 1
    while (opts.outWidth / sampleSize > maxDim || opts.outHeight / sampleSize > maxDim) {
      sampleSize *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
  }

  fun decodeSampledUriBitmap(context: Context, uri: Uri, maxDim: Int = 1400): Bitmap? {
    return runCatching {
      val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, boundsOpts)
      }
      var sampleSize = 1
      while (boundsOpts.outWidth / sampleSize > maxDim || boundsOpts.outHeight / sampleSize > maxDim) {
        sampleSize *= 2
      }
      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
      }
    }.getOrNull()
  }

  fun downscaleBitmapIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
    val w = src.width
    val h = src.height
    if (w <= maxDim && h <= maxDim) return src
    val scale = maxDim.toFloat() / max(w, h)
    return Bitmap.createScaledBitmap(
      src,
      (w * scale).toInt().coerceAtLeast(1),
      (h * scale).toInt().coerceAtLeast(1),
      true,
    )
  }

  private fun rotateBitmapIfNeeded(src: Bitmap, degrees: Int): Bitmap {
    val normalized = ((degrees % 360) + 360) % 360
    if (normalized == 0) return src
    val matrix = Matrix().apply { postRotate(normalized.toFloat()) }
    return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
  }
}

private class StructuredTextExtractor(
  private val pageIndex: Int,
  private val pageW: Float,
  private val pageH: Float,
) : PDFTextStripper() {

  private data class RawSpan(
    val text: String,
    val x: Float,
    val yTop: Float,
    val width: Float,
    val height: Float,
    val fontSizePt: Float,
    val fontStyle: PdfFontStyle,
  )

  private val spans = mutableListOf<RawSpan>()

  init {
    sortByPosition = true
  }

  override fun writeString(text: String, textPositions: MutableList<TextPosition>) {
    val trimmed = text.trim()
    if (trimmed.isEmpty() || textPositions.isEmpty()) return

    var currentGroup = mutableListOf<TextPosition>()
    for (tp in textPositions) {
      if (currentGroup.isEmpty()) {
        currentGroup.add(tp)
      } else {
        val prev = currentGroup.last()
        val prevEnd = prev.xDirAdj + prev.widthDirAdj
        val gap = tp.xDirAdj - prevEnd
        val sameLine = abs(tp.yDirAdj - prev.yDirAdj) < max(2f, prev.fontSizeInPt * 0.45f)
        if (sameLine && gap < max(12f, prev.fontSizeInPt * 1.9f)) {
          currentGroup.add(tp)
        } else {
          flushGroup(currentGroup)
          currentGroup = mutableListOf(tp)
        }
      }
    }
    flushGroup(currentGroup)
  }

  private fun flushGroup(group: List<TextPosition>) {
    val rawStr = buildString {
      var prevEnd = Float.NaN
      for (tp in group) {
        val u = tp.unicode
        if (!prevEnd.isNaN() && tp.xDirAdj - prevEnd > tp.widthOfSpace * 0.45f && u != " ") {
          append(' ')
        }
        append(u)
        prevEnd = tp.xDirAdj + tp.widthDirAdj
      }
    }.trim()

    if (rawStr.isEmpty()) return

    val minX = group.minOf { it.xDirAdj }
    val maxX = group.maxOf { it.xDirAdj + it.widthDirAdj }
    val avgFontSize = group.map { it.fontSizeInPt }.average().toFloat().coerceIn(7f, 72f)
    val maxHeight = group.maxOf { max(it.heightDir, avgFontSize * 0.9f) }
    val baselineY = group.map { it.yDirAdj }.average().toFloat()
    val topY = (baselineY - maxHeight * 0.95f).coerceAtLeast(0f)

    val fontName = group.firstOrNull()?.font?.name?.lowercase().orEmpty()
    val fontStyle =
      when {
        fontName.contains("mono") || fontName.contains("courier") -> PdfFontStyle.MONO
        fontName.contains("serif") || fontName.contains("times") || fontName.contains("playfair") ->
          if (fontName.contains("bold")) PdfFontStyle.SERIF_BOLD else PdfFontStyle.SERIF
        fontName.contains("bold") || fontName.contains("semibold") -> PdfFontStyle.SANS_BOLD
        else -> PdfFontStyle.SANS
      }

    spans.add(
      RawSpan(
        text = rawStr,
        x = minX,
        yTop = topY,
        width = max(18f, maxX - minX),
        height = max(avgFontSize * 1.25f, maxHeight * 1.28f),
        fontSizePt = avgFontSize,
        fontStyle = fontStyle,
      )
    )
  }

  fun buildTextElements(): List<PdfTextElement> {
    return spans.map { span ->
      val nx = (span.x / pageW).coerceIn(0f, 0.96f)
      val ny = (span.yTop / pageH).coerceIn(0f, 0.96f)
      val nw = (span.width / pageW).coerceIn(0.04f, 1f - nx)
      val nh = (span.height / pageH).coerceIn(0.015f, 1f - ny)
      PdfTextElement(
        id = UUID.randomUUID().toString(),
        pageIndex = pageIndex,
        originalText = span.text,
        text = span.text,
        normX = nx,
        normY = ny,
        normWidth = nw,
        normHeight = nh,
        origNormX = nx,
        origNormY = ny,
        origNormWidth = nw,
        origNormHeight = nh,
        fontSizePt = span.fontSizePt,
        fontStyle = span.fontStyle,
        isOriginal = true,
      )
    }
  }
}

private class ImageBoundsExtractor(
  private val pageIndex: Int,
  private val cropBox: PDRectangle,
) : PDFStreamEngine() {

  val extractedImages = mutableListOf<PdfImageElement>()

  init {
    addOperator(Concatenate())
    addOperator(Save())
    addOperator(Restore())
    addOperator(SetGraphicsStateParameters())
    addOperator(SetMatrix())
    addOperator(DrawObject())
  }

  override fun processOperator(operator: Operator, operands: MutableList<COSBase>) {
    if (operator.name == "Do" && operands.isNotEmpty()) {
      val objectName = operands[0] as? COSName
      if (objectName != null) {
        val xObject: PDXObject? = runCatching { resources?.getXObject(objectName) }.getOrNull()
        when (xObject) {
          is PDImageXObject -> {
            recordImage(objectName.name, xObject)
          }
          is PDFormXObject -> {
            runCatching { showForm(xObject) }
          }
        }
      }
    } else {
      super.processOperator(operator, operands)
    }
  }

  private fun recordImage(name: String, imageXObject: PDImageXObject) {
    val ctm = graphicsState.currentTransformationMatrix
    // Unit square corners in image space transformed to PDF user space
    val p0 = ctm.transformPoint(0f, 0f)
    val p1 = ctm.transformPoint(1f, 0f)
    val p2 = ctm.transformPoint(0f, 1f)
    val p3 = ctm.transformPoint(1f, 1f)

    val minX = minOf(p0.x, p1.x, p2.x, p3.x)
    val maxX = maxOf(p0.x, p1.x, p2.x, p3.x)
    val minY = minOf(p0.y, p1.y, p2.y, p3.y)
    val maxY = maxOf(p0.y, p1.y, p2.y, p3.y)

    val pageW = max(1f, cropBox.width)
    val pageH = max(1f, cropBox.height)

    val nx = ((minX - cropBox.lowerLeftX) / pageW).coerceIn(0f, 0.98f)
    val nw = ((maxX - minX) / pageW).coerceIn(0.02f, 1f - nx)
    val topFromCropTop = cropBox.upperRightY - maxY
    val ny = (topFromCropTop / pageH).coerceIn(0f, 0.98f)
    val nh = ((maxY - minY) / pageH).coerceIn(0.02f, 1f - ny)

    val bitmap =
      runCatching {
        imageXObject.image?.let { PdfEngine.downscaleBitmapIfNeeded(it, 720) }
      }.getOrNull()

    extractedImages.add(
      PdfImageElement(
        id = UUID.randomUUID().toString(),
        pageIndex = pageIndex,
        xObjectName = name,
        normX = nx,
        normY = ny,
        normWidth = nw,
        normHeight = nh,
        origNormX = nx,
        origNormY = ny,
        origNormWidth = nw,
        origNormHeight = nh,
        displayBitmap = bitmap,
        isOriginal = true,
      )
    )
  }
}
