package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CuratedGallery
import com.example.model.PdfFontStyle
import com.example.model.PdfImageElement
import com.example.model.PdfPageMeta
import com.example.model.PdfTextElement
import com.example.pdf.PdfEngine
import com.example.ui.theme.CoralInk
import kotlin.math.roundToInt

private val textInkPalette =
  listOf(
    0xFF0F172A.toInt(),
    0xFF334155.toInt(),
    0xFF1D4ED8.toInt(),
    0xFFF05D43.toInt(),
    0xFF059669.toInt(),
    0xFFFFFFFF.toInt(),
  )

private val maskPalette: List<Pair<String, Int?>> =
  listOf(
    "White" to 0xFFFFFFFF.toInt(),
    "Slate" to 0xFFF1F5F9.toInt(),
    "Navy" to 0xFF0F172A.toInt(),
    "None" to null,
  )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextEditorBottomSheet(
  element: PdfTextElement,
  onDismiss: () -> Unit,
  onApply: (String, Float, PdfFontStyle, Int, Int?) -> Unit,
  onDelete: () -> Unit,
  onReset: () -> Unit,
) {
  var textValue by remember(element.id) { mutableStateOf(element.text) }
  var fontSize by remember(element.id) { mutableFloatStateOf(element.fontSizePt) }
  var fontStyle by remember(element.id) { mutableStateOf(element.fontStyle) }
  var textColor by remember(element.id) { mutableIntStateOf(element.textColorArgb) }
  var coverColor by remember(element.id) { mutableStateOf(element.coverColorArgb) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (element.isOriginal) "Edit PDF Text Block" else "Edit Added Text",
          style = MaterialTheme.typography.titleLarge,
        )
        Row {
          if (element.isOriginal && element.isModified) {
            IconButton(onClick = onReset, modifier = Modifier.minimumInteractiveComponentSize()) {
              Icon(Icons.Outlined.Restore, contentDescription = "Reset text to original")
            }
          }
          IconButton(
            onClick = onDelete,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_text_button"),
          ) {
            Icon(
              Icons.Outlined.DeleteOutline,
              contentDescription = "Delete or redact text",
              tint = CoralInk,
            )
          }
        }
      }

      OutlinedTextField(
        value = textValue,
        onValueChange = { textValue = it },
        label = { Text("Text content") },
        minLines = 2,
        maxLines = 5,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("edit_text_input"),
      )

      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("Font Size", style = MaterialTheme.typography.labelLarge)
          Text(
            text = "${fontSize.roundToInt()} pt",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Slider(
          value = fontSize,
          onValueChange = { fontSize = it },
          valueRange = 8f..48f,
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Typeface", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PdfFontStyle.entries.forEach { style ->
            FilterChip(
              selected = fontStyle == style,
              onClick = { fontStyle = style },
              label = { Text(style.label) },
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Ink Color", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          textInkPalette.forEach { argb ->
            val selected = textColor == argb
            Box(
              modifier =
                Modifier.size(34.dp)
                  .clip(CircleShape)
                  .background(Color(argb))
                  .border(
                    width = if (selected) 3.dp else 1.dp,
                    color =
                      if (selected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outline,
                    shape = CircleShape,
                  )
                  .clickable { textColor = argb },
              contentAlignment = Alignment.Center,
            ) {
              if (selected) {
                Icon(
                  Icons.Rounded.Check,
                  contentDescription = "Selected color",
                  tint = if (argb == 0xFFFFFFFF.toInt()) Color.Black else Color.White,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }
      }

      if (element.isOriginal) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Original Text Cover Mask", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            maskPalette.forEach { (label, argb) ->
              FilterChip(
                selected = coverColor == argb,
                onClick = { coverColor = argb },
                label = { Text(label) },
              )
            }
          }
        }
      }

      Button(
        onClick = { onApply(textValue, fontSize, fontStyle, textColor, coverColor) },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("apply_text_edit_button"),
      ) {
        Icon(Icons.Rounded.Check, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Apply Text Changes")
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageEditorBottomSheet(
  targetElement: PdfImageElement?,
  onDismiss: () -> Unit,
  onPickFromGallery: () -> Unit,
  onPickCuratedDrawable: (Int) -> Unit,
  onRotate90: (() -> Unit)? = null,
  onAlphaChange: ((Float) -> Unit)? = null,
  onDelete: (() -> Unit)? = null,
  onReset: (() -> Unit)? = null,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 26.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = if (targetElement != null) "Edit Image" else "Insert Image",
            style = MaterialTheme.typography.titleLarge,
          )
        }
        Row {
          if (targetElement != null && targetElement.isOriginal && (targetElement.isReplaced || targetElement.isMovedOrResized || targetElement.rotationDegrees != 0)) {
            IconButton(onClick = { onReset?.invoke() }) {
              Icon(Icons.Outlined.Restore, contentDescription = "Reset image to original")
            }
          }
          if (targetElement != null && onDelete != null) {
            IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_image_button")) {
              Icon(
                Icons.Outlined.DeleteOutline,
                contentDescription = "Remove image",
                tint = CoralInk,
              )
            }
          }
        }
      }

      if (targetElement != null) {
        val activeBmp = targetElement.replacementBitmap ?: targetElement.displayBitmap
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
              .border(1.dp, CoralInk.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
              .padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (activeBmp != null && !activeBmp.isRecycled) {
            Image(
              bitmap = activeBmp.asImageBitmap(),
              contentDescription = "Current PDF image preview",
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(88.dp).clip(RoundedCornerShape(12.dp)),
            )
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "${targetElement.rotationDegrees}°  •  ${(targetElement.alpha * 100).roundToInt()}%",
              style = MaterialTheme.typography.titleMedium,
            )
          }
          if (onRotate90 != null) {
            FilledTonalButton(
              onClick = onRotate90,
              modifier = Modifier.testTag("rotate_image_button"),
            ) {
              Icon(Icons.Outlined.RotateRight, contentDescription = "Rotate 90 degrees")
            }
          }
        }

        if (onAlphaChange != null) {
          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Opacity", style = MaterialTheme.typography.labelLarge)
              Text(
                text = "${(targetElement.alpha * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
              )
            }
            Slider(
              value = targetElement.alpha,
              onValueChange = onAlphaChange,
              valueRange = 0.2f..1f,
            )
          }
        }
      }

      Button(
        onClick = onPickFromGallery,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("device_photo_picker_button"),
      ) {
        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(
          if (targetElement != null) "Replace from Device Photos" else "Choose from Device Photos"
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Or use Studio Curated Photography",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          items(CuratedGallery.items) { stock ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              modifier =
                Modifier.width(136.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                  .clickable { onPickCuratedDrawable(stock.drawableRes) }
                  .testTag("curated_img_${stock.id}"),
            ) {
              Column {
                Image(
                  painter = painterResource(id = stock.drawableRes),
                  contentDescription = stock.title,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
                )
                Column(modifier = Modifier.padding(8.dp)) {
                  Text(
                    text = stock.title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = stock.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageElementsSheet(
  textElements: List<PdfTextElement>,
  imageElements: List<PdfImageElement>,
  onSelectText: (PdfTextElement) -> Unit,
  onSelectImage: (PdfImageElement) -> Unit,
  onDismiss: () -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("Page Elements", style = MaterialTheme.typography.titleLarge)

      LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (imageElements.any { !it.isDeleted }) {
          item {
            Text(
              text = "IMAGES",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          items(imageElements.filter { !it.isDeleted }, key = { it.id }) { img ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
              modifier =
                Modifier.fillMaxWidth()
                  .border(1.dp, CoralInk.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { onSelectImage(img) },
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                val bmp = img.replacementBitmap ?: img.displayBitmap
                if (bmp != null && !bmp.isRecycled) {
                  Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Detected PDF image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(68.dp).clip(RoundedCornerShape(10.dp)),
                  )
                } else {
                  Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(44.dp))
                }
                Text(
                  text = img.xObjectName ?: "Image",
                  style = MaterialTheme.typography.titleMedium,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }

        if (textElements.any { !it.isDeleted }) {
          item {
            Spacer(Modifier.height(4.dp))
            Text(
              text = "TEXT BLOCKS",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          items(textElements.filter { !it.isDeleted }, key = { it.id }) { txt ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
              modifier =
                Modifier.fillMaxWidth()
                  .border(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    RoundedCornerShape(14.dp),
                  )
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { onSelectText(txt) },
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  Icons.Outlined.TextFields,
                  contentDescription = null,
                  tint = if (txt.isModified) CoralInk else MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = txt.text,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${txt.fontSizePt.roundToInt()}pt • ${txt.fontStyle.label}" +
                      if (txt.isModified) " • Edited" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PagesManagerSheet(
  pages: List<PdfPageMeta>,
  currentPageIndex: Int,
  onSelectPage: (Int) -> Unit,
  onMutatePage: (PdfEngine.PageStructureAction) -> Unit,
  onDismiss: () -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 26.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Manage Pages (${pages.size})", style = MaterialTheme.typography.titleLarge)
        FilledTonalButton(
          onClick = { onMutatePage(PdfEngine.PageStructureAction.AddBlankAfter(currentPageIndex)) },
          modifier = Modifier.testTag("add_blank_page_button"),
        ) {
          Icon(Icons.Rounded.NoteAdd, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Add Page")
        }
      }

      LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(pages, key = { it.pageIndex }) { page ->
          val active = page.pageIndex == currentPageIndex
          Surface(
            shape = RoundedCornerShape(14.dp),
            color =
              if (active) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.38f),
            modifier =
              Modifier.fillMaxWidth()
                .border(
                  width = if (active) 1.5.dp else 1.dp,
                  color =
                    if (active) MaterialTheme.colorScheme.primary
                    else CoralInk.copy(alpha = 0.35f),
                  shape = RoundedCornerShape(14.dp),
                )
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                  onSelectPage(page.pageIndex)
                  onDismiss()
                },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column {
                Text(
                  text = "Page ${page.pageIndex + 1}",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                )
                Text(
                  text = "${page.widthPt.roundToInt()} × ${page.heightPt.roundToInt()} pt",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Row {
                IconButton(
                  onClick = {
                    onMutatePage(PdfEngine.PageStructureAction.RotatePage(page.pageIndex))
                  }
                ) {
                  Icon(Icons.Outlined.RotateRight, contentDescription = "Rotate page 90 degrees")
                }
                if (pages.size > 1) {
                  IconButton(
                    onClick = {
                      onMutatePage(PdfEngine.PageStructureAction.DeletePage(page.pageIndex))
                    }
                  ) {
                    Icon(
                      Icons.Outlined.DeleteOutline,
                      contentDescription = "Delete page",
                      tint = CoralInk,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(
  fileName: String,
  hasUnsavedChanges: Boolean,
  isAdFree: Boolean,
  exportPasses: Int,
  onSaveWorkspace: () -> Unit,
  onExportDevice: () -> Unit,
  onShare: () -> Unit,
  onOpenProRewards: () -> Unit,
  onDismiss: () -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Save & Export PDF", style = MaterialTheme.typography.titleLarge)
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable {
            onDismiss()
            onOpenProRewards()
          },
        ) {
          Text(
            text = if (isAdFree) "PRO" else "$exportPasses passes",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
      Text(
        text = fileName,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      HorizontalDivider()

      Button(
        onClick = {
          onSaveWorkspace()
          onDismiss()
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_workspace_button"),
      ) {
        Icon(Icons.Outlined.Save, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(if (hasUnsavedChanges) "Save Edits to PDF" else "Flatten & Re-Save PDF")
      }

      FilledTonalButton(
        onClick = {
          onExportDevice()
          onDismiss()
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("export_device_button"),
      ) {
        Icon(Icons.Outlined.FileDownload, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Export Copy to Device Storage")
      }

      OutlinedButton(
        onClick = {
          onShare()
          onDismiss()
        },
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.outlinedButtonColors(),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("share_pdf_button"),
      ) {
        Icon(Icons.Outlined.Share, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Share PDF")
      }
    }
  }
}
