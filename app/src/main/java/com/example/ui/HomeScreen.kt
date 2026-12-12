package com.example.ui

import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.model.PdfDocumentRecord
import com.example.ui.theme.CoralInk
import com.example.ui.theme.DeepCobalt
import com.example.ui.theme.ElectricCobalt
import com.example.ui.theme.EmeraldAccent
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  viewModel: HomeViewModel,
  monetizationViewModel: MonetizationViewModel,
  onOpenDocument: (String) -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val isAdFree by monetizationViewModel.isAdFree.collectAsStateWithLifecycle()
  val exportPasses by monetizationViewModel.exportPasses.collectAsStateWithLifecycle()
  val adState by monetizationViewModel.adState.collectAsStateWithLifecycle()
  val billingState by monetizationViewModel.billingState.collectAsStateWithLifecycle()
  val monetizationMsg by monetizationViewModel.feedbackMessage.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }
  var showProSheet by remember { mutableStateOf(false) }

  val pdfPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
      if (uri != null) {
        viewModel.importPdf(uri, onOpenDocument)
      }
    }

  LaunchedEffect(uiState.errorMessage, monetizationMsg, billingState.statusMessage) {
    val err = uiState.errorMessage ?: monetizationMsg ?: billingState.statusMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(err)
    viewModel.clearError()
    monetizationViewModel.consumeMessages()
  }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    floatingActionButton = {
      FloatingActionButton(
        onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
        containerColor = MaterialTheme.colorScheme.secondary,
        contentColor = Color.White,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.testTag("upload_pdf_fab"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 18.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(imageVector = Icons.Rounded.FileOpen, contentDescription = "Upload PDF")
          Text(text = "Upload PDF", style = MaterialTheme.typography.labelLarge)
        }
      }
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier =
        Modifier.fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .padding(innerPadding)
    ) {
      val columns = if (maxWidth >= 720.dp) 2 else 1

      LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize().widthIn(max = 1040.dp).align(Alignment.TopCenter),
      ) {
        // Top Header Bar
        item(span = { GridItemSpan(columns) }) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(DeepCobalt, CoralInk))),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.EditNote,
                  contentDescription = "Folio PDF logo",
                  tint = Color.White,
                  modifier = Modifier.size(26.dp),
                )
              }
              Text(
                text = "Folio PDF",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
              )
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isAdFree) EmeraldAccent else CoralInk,
                contentColor = Color.White,
                modifier =
                  Modifier.clip(RoundedCornerShape(999.dp))
                    .clickable { showProSheet = true }
                    .testTag("remove_ads_chip"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = "Remove Ads or Rewards",
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = if (isAdFree) "PRO" else "No Ads",
                    style = MaterialTheme.typography.labelLarge,
                  )
                }
              }

              IconButton(
                onClick = { viewModel.toggleDarkTheme(!uiState.darkTheme) },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("theme_toggle_button"),
              ) {
                Icon(
                  imageVector =
                    if (uiState.darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                  contentDescription = "Toggle studio theme",
                  tint = MaterialTheme.colorScheme.onBackground,
                )
              }
            }
          }
        }

        // Hero Studio Card
        item(span = { GridItemSpan(columns) }) {
          StudioHeroCard(
            isBusy = uiState.isImporting,
            onUploadClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
            onBlankClick = { viewModel.createBlankPdf(onOpenDocument) },
            onSampleClick = { viewModel.openOrCreateSample(onOpenDocument) },
          )
        }

        // Search Bar
        item(span = { GridItemSpan(columns) }) {
          OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = viewModel::onSearchQueryChanged,
            placeholder = { Text("Search your workspace PDFs...") },
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search documents",
              )
            },
            trailingIcon = {
              if (uiState.searchQuery.isNotEmpty()) {
                IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear search",
                  )
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
              ),
            modifier = Modifier.fillMaxWidth().testTag("search_pdfs_input"),
          )
        }

        // Section Label
        item(span = { GridItemSpan(columns) }) {
          Text(
            text = "Recent PDFs",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 4.dp),
          )
        }

        if (uiState.documents.isEmpty()) {
          item(span = { GridItemSpan(columns) }) {
            EmptyWorkspaceState(
              darkTheme = uiState.darkTheme,
              onUploadClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
              onSampleClick = { viewModel.openOrCreateSample(onOpenDocument) },
            )
          }
        } else {
          itemsIndexed(uiState.documents, key = { _, doc -> doc.id }) { index, doc ->
            AnimatedVisibility(
              visible = true,
              enter = fadeIn() + slideInVertically { it / 4 },
            ) {
              DocumentWorkspaceCard(
                record = doc,
                colorIndex = index,
                darkTheme = uiState.darkTheme,
                formattedSize = Formatter.formatShortFileSize(context, doc.fileSizeBytes),
                relativeTime =
                  DateUtils.getRelativeTimeSpanString(
                      doc.lastModifiedMillis,
                      System.currentTimeMillis(),
                      DateUtils.MINUTE_IN_MILLIS,
                    )
                    .toString(),
                onOpen = { onOpenDocument(doc.id) },
                onDelete = { viewModel.deleteDocument(doc) },
              )
            }
          }
        }
      }
    }
  }

  if (showProSheet) {
    RemoveAdsAndRewardsSheet(
      isAdFree = isAdFree,
      exportPasses = exportPasses,
      adState = adState,
      billingState = billingState,
      onBuyRemoveAds = {
        context.findActivity()?.let { monetizationViewModel.buyRemoveAds(it) }
      },
      onRestorePurchases = { monetizationViewModel.restorePurchases() },
      onWatchRewardedAd = {
        context.findActivity()?.let { monetizationViewModel.watchRewardedAd(it) }
      },
      onDismiss = { showProSheet = false },
    )
  }
}

@Composable
private fun StudioHeroCard(
  isBusy: Boolean,
  onUploadClick: () -> Unit,
  onBlankClick: () -> Unit,
  onSampleClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = Color.Transparent,
    shadowElevation = 6.dp,
    modifier = Modifier.fillMaxWidth().testTag("studio_hero_card"),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.linearGradient(
              colors =
                listOf(
                  Color(0xFF1D4ED8),
                  Color(0xFF6D28D9),
                  Color(0xFFDB2777),
                )
            )
          )
          .padding(22.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "PDF Studio",
        style = MaterialTheme.typography.headlineMedium,
        color = Color.White,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onUploadClick,
          enabled = !isBusy,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = Color(0xFFFFB703),
              contentColor = Color(0xFF0F172A),
            ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("hero_upload_button"),
        ) {
          if (isBusy) {
            CircularProgressIndicator(
              color = Color(0xFF0F172A),
              strokeWidth = 2.dp,
              modifier = Modifier.size(18.dp),
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.FileOpen,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("Open PDF", maxLines = 1, fontWeight = FontWeight.Bold)
          }
        }

        FilledTonalButton(
          onClick = onBlankClick,
          enabled = !isBusy,
          colors =
            ButtonDefaults.filledTonalButtonColors(
              containerColor = Color.White.copy(alpha = 0.22f),
              contentColor = Color.White,
            ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("new_blank_pdf_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.NoteAdd,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Blank", maxLines = 1)
        }

        FilledTonalButton(
          onClick = onSampleClick,
          enabled = !isBusy,
          colors =
            ButtonDefaults.filledTonalButtonColors(
              containerColor = Color.White.copy(alpha = 0.22f),
              contentColor = Color.White,
            ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("sample_pdf_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = Color(0xFFFDE047),
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text("Sample", maxLines = 1)
        }
      }
    }
  }
}

private data class CardColorTheme(
  val startColor: Color,
  val endColor: Color,
  val borderColor: Color,
  val accentColor: Color,
  val badgeBg: Color,
)

@Composable
private fun rememberCardTheme(index: Int, darkTheme: Boolean): CardColorTheme {
  val lightThemes =
    listOf(
      CardColorTheme(
        startColor = Color(0xFFE0ECFF),
        endColor = Color(0xFFEDE9FE),
        borderColor = Color(0xFF93C5FD),
        accentColor = Color(0xFF1D4ED8),
        badgeBg = Color(0xFFDBEAFE),
      ),
      CardColorTheme(
        startColor = Color(0xFFFFE8E0),
        endColor = Color(0xFFFFF1E6),
        borderColor = Color(0xFFFCA5A5),
        accentColor = Color(0xFFDC2626),
        badgeBg = Color(0xFFFEE2E2),
      ),
      CardColorTheme(
        startColor = Color(0xFFD1FAE5),
        endColor = Color(0xFFE0F2FE),
        borderColor = Color(0xFF6EE7B7),
        accentColor = Color(0xFF047857),
        badgeBg = Color(0xFFA7F3D0),
      ),
      CardColorTheme(
        startColor = Color(0xFFF3E8FF),
        endColor = Color(0xFFFCE7F3),
        borderColor = Color(0xFFD8B4FE),
        accentColor = Color(0xFF7E22CE),
        badgeBg = Color(0xFFE9D5FF),
      ),
      CardColorTheme(
        startColor = Color(0xFFFEF3C7),
        endColor = Color(0xFFFFEDD5),
        borderColor = Color(0xFFFCD34D),
        accentColor = Color(0xFFB45309),
        badgeBg = Color(0xFFFDE68A),
      ),
    )

  val darkThemes =
    listOf(
      CardColorTheme(
        startColor = Color(0xFF172554),
        endColor = Color(0xFF2E1065),
        borderColor = Color(0xFF3B82F6),
        accentColor = Color(0xFF93C5FD),
        badgeBg = Color(0xFF1E3A8A),
      ),
      CardColorTheme(
        startColor = Color(0xFF451A1A),
        endColor = Color(0xFF4C1D3D),
        borderColor = Color(0xFFF87171),
        accentColor = Color(0xFFFCA5A5),
        badgeBg = Color(0xFF7F1D1D),
      ),
      CardColorTheme(
        startColor = Color(0xFF064E3B),
        endColor = Color(0xFF0C4A6E),
        borderColor = Color(0xFF34D399),
        accentColor = Color(0xFF6EE7B7),
        badgeBg = Color(0xFF065F46),
      ),
      CardColorTheme(
        startColor = Color(0xFF3B0764),
        endColor = Color(0xFF500724),
        borderColor = Color(0xFFC084FC),
        accentColor = Color(0xFFE9D5FF),
        badgeBg = Color(0xFF581C87),
      ),
      CardColorTheme(
        startColor = Color(0xFF451A03),
        endColor = Color(0xFF431407),
        borderColor = Color(0xFFFBBF24),
        accentColor = Color(0xFFFDE68A),
        badgeBg = Color(0xFF78350F),
      ),
    )

  val list = if (darkTheme) darkThemes else lightThemes
  return list[index % list.size]
}

@Composable
private fun DocumentWorkspaceCard(
  record: PdfDocumentRecord,
  colorIndex: Int,
  darkTheme: Boolean,
  formattedSize: String,
  relativeTime: String,
  onOpen: () -> Unit,
  onDelete: () -> Unit,
) {
  val palette = rememberCardTheme(colorIndex, darkTheme)

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = Color.Transparent,
    tonalElevation = 2.dp,
    modifier =
      Modifier.fillMaxWidth()
        .border(1.5.dp, palette.borderColor, RoundedCornerShape(22.dp))
        .clip(RoundedCornerShape(22.dp))
        .clickable(onClick = onOpen)
        .testTag("doc_card_${record.id}"),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .background(Brush.linearGradient(listOf(palette.startColor, palette.endColor)))
          .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Larger Page 1 Thumbnail / Image Icon
      Box(
        modifier =
          Modifier.width(92.dp)
            .aspectRatio(0.75f)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .border(1.5.dp, palette.borderColor, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
      ) {
        val thumbFile = record.thumbnailPath?.let { File(it) }
        if (thumbFile != null && thumbFile.exists()) {
          AsyncImage(
            model = thumbFile,
            contentDescription = "Preview of ${record.displayName}",
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Icon(
            imageVector = Icons.Outlined.Description,
            contentDescription = null,
            tint = palette.accentColor,
            modifier = Modifier.size(42.dp),
          )
        }
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = record.displayName,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )

        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = palette.badgeBg,
          ) {
            Text(
              text = "${record.pageCount}p",
              style = MaterialTheme.typography.labelMedium,
              color = palette.accentColor,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
          Text(
            text = formattedSize,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      IconButton(
        onClick = onDelete,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_doc_${record.id}"),
      ) {
        Icon(
          imageVector = Icons.Outlined.DeleteOutline,
          contentDescription = "Remove ${record.displayName}",
          tint = palette.accentColor,
        )
      }
    }
  }
}

@Composable
private fun EmptyWorkspaceState(
  darkTheme: Boolean,
  onUploadClick: () -> Unit,
  onSampleClick: () -> Unit,
) {
  val gradient =
    if (darkTheme) listOf(Color(0xFF1E1B4B), Color(0xFF0F3D3E))
    else listOf(Color(0xFFE0E7FF), Color(0xFFD1FAE5))
  val border = if (darkTheme) ElectricCobalt else Color(0xFF818CF8)

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = Color.Transparent,
    modifier =
      Modifier.fillMaxWidth()
        .border(1.5.dp, border, RoundedCornerShape(24.dp))
        .clip(RoundedCornerShape(24.dp)),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .background(Brush.linearGradient(gradient))
          .padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.Description,
        contentDescription = null,
        tint = if (darkTheme) Color(0xFF93C5FD) else DeepCobalt,
        modifier = Modifier.size(56.dp),
      )
      Text(
        text = "No PDFs yet",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
          onClick = onUploadClick,
          colors = ButtonDefaults.buttonColors(containerColor = CoralInk, contentColor = Color.White),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text("Upload PDF")
        }
        FilledTonalButton(
          onClick = onSampleClick,
          colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = EmeraldAccent.copy(alpha = 0.2f),
            contentColor = if (darkTheme) Color(0xFF6EE7B7) else Color(0xFF047857),
          ),
        ) {
          Text("Try Sample")
        }
      }
    }
  }
}
