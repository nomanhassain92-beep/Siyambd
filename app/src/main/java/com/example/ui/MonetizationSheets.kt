package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.monetization.BillingUiState
import com.example.monetization.RewardedAdUiState
import com.example.ui.theme.CoralInk
import com.example.ui.theme.EmeraldAccent

tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoveAdsAndRewardsSheet(
  isAdFree: Boolean,
  exportPasses: Int,
  adState: RewardedAdUiState,
  billingState: BillingUiState,
  title: String = "Pro & Rewards",
  onBuyRemoveAds: () -> Unit,
  onRestorePurchases: () -> Unit,
  onWatchRewardedAd: () -> Unit,
  onDismiss: () -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Colorful Pro Status Card
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(
              1.5.dp,
              if (isAdFree) EmeraldAccent else Color(0xFF818CF8),
              RoundedCornerShape(20.dp),
            ),
      ) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                Brush.linearGradient(
                  if (isAdFree) listOf(Color(0xFF065F46), Color(0xFF047857))
                  else listOf(Color(0xFF1D4ED8), Color(0xFF7C3AED))
                )
              )
              .padding(18.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Box(
            modifier =
              Modifier.size(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector =
                if (isAdFree) Icons.Rounded.CheckCircle else Icons.Rounded.WorkspacePremium,
              contentDescription = null,
              tint = Color(0xFFFDE047),
              modifier = Modifier.size(30.dp),
            )
          }

          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = if (isAdFree) "Ad-Free Pro Active" else title,
              style = MaterialTheme.typography.titleLarge,
              color = Color.White,
            )
            Text(
              text =
                if (isAdFree) "Unlimited exports without ads"
                else "Export passes: $exportPasses",
              style = MaterialTheme.typography.labelLarge,
              color = Color.White.copy(alpha = 0.88f),
            )
          }
        }
      }

      if (!isAdFree) {
        val priceSuffix = billingState.formattedPrice?.let { " • $it" } ?: ""
        Button(
          onClick = onBuyRemoveAds,
          enabled = !billingState.isPurchasing,
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = CoralInk,
              contentColor = Color.White,
            ),
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("buy_remove_ads_button"),
        ) {
          Icon(Icons.Rounded.WorkspacePremium, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(
            text = "Remove Ads Forever$priceSuffix",
            fontWeight = FontWeight.Bold,
          )
        }

        FilledTonalButton(
          onClick = onWatchRewardedAd,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("watch_rewarded_ad_button"),
        ) {
          Icon(Icons.Rounded.PlayCircle, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(
            text =
              when {
                adState.isAdReady -> "Watch Rewarded Ad (+1 Export Pass)"
                adState.isLoading -> "Loading Test Ad..."
                else -> "Load & Watch Test Ad (+1 Pass)"
              }
          )
        }

        OutlinedButton(
          onClick = onRestorePurchases,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("restore_purchases_button"),
        ) {
          Icon(Icons.Rounded.Restore, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Restore Purchase")
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = EmeraldAccent,
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = "Thank you for upgrading!",
            style = MaterialTheme.typography.titleMedium,
          )
        }
      }
    }
  }
}
