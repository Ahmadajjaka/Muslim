package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.OfflinePreloadState
import com.example.data.model.AdminInviteItem
import com.example.ui.components.InlineVoiceMicButton
import com.example.ui.components.OfflineDatabasePreloadCard
import com.example.util.AppStrings

@Composable
fun MoreHubScreen(
  isArabic: Boolean,
  isVerifiedAdmin: Boolean,
  onNavigateAdhkar: () -> Unit,
  onNavigateHadith: () -> Unit,
  onNavigateAi: () -> Unit,
  onNavigateIslamicContent: () -> Unit,
  onNavigatePro: () -> Unit,
  onNavigateAdmin: () -> Unit,
  onNavigateCounter: () -> Unit = {},
  preloadState: OfflinePreloadState = OfflinePreloadState(),
  autoPreloadEnabled: Boolean = true,
  onToggleAutoPreload: (Boolean) -> Unit = {},
  onStartFullPreload: () -> Unit = {},
  pendingAdminInvite: AdminInviteItem? = null,
  isClaimingAdmin: Boolean = false,
  adminClaimError: String? = null,
  onClaimAdminInvite: (String) -> Unit = {},
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isArabic) "المكتبة والخدمات الإسلامية" else "Islamic Library & Services",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = AppStrings.managerCredit(isArabic),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        InlineVoiceMicButton(
          tagSuffix = "more",
          isListeningHere = isVoiceListeningHere,
          onClick = onVoiceMicClick,
          contentDescriptionText = if (isArabic) "المساعد الصوتي الذكي" else "Voice Assistant"
        )
      }
    }

    item {
      MoreTile(
        title = if (isArabic) "المساعد الصوتي الذكي المحلي (بدون إنترنت)" else "Offline AI Voice Assistant",
        subtitle = if (isArabic) "تحدث بالعربية الفصحى أو العامية لتنفيذ الأوامر والبحث وإدارة النماذج" else "Speak Arabic offline to control app, search & manage models",
        icon = Icons.Filled.Mic,
        onClick = onVoiceMicClick,
        modifier = Modifier.testTag("more_voice_assistant_tile")
      )
    }

    item {
      OfflineDatabasePreloadCard(
        isArabic = isArabic,
        preloadState = preloadState,
        autoPreloadEnabled = autoPreloadEnabled,
        onToggleAutoPreload = onToggleAutoPreload,
        onStartFullPreload = onStartFullPreload
      )
    }

    item {
      MoreTile(
        title = if (isArabic) "العدّادة الإلكترونية الحقيقية 3D" else "Real 3D Electronic Counter",
        subtitle = if (isArabic) "واجهة عدّادة مستقلة باهتزاز حقيقي وألوان متعددة" else "Dedicated hardware-feel vibrating digital counter",
        icon = Icons.Filled.TouchApp,
        onClick = onNavigateCounter
      )
    }
    item {
      MoreTile(
        title = AppStrings.adhkarTasbeeh(isArabic),
        subtitle = if (isArabic) "أذكار الصباح والمساء والنوم وبعد الصلاة + السبحة" else "Morning, evening, prayer Adhkar & Tasbeeh",
        icon = Icons.Filled.Favorite,
        onClick = onNavigateAdhkar
      )
    }
    item {
      MoreTile(
        title = AppStrings.hadithLibrary(isArabic),
        subtitle = if (isArabic) "البخاري ومسلم والسنن الأربعة مع التخريج والدرجة" else "Bukhari, Muslim & Sunan with grading",
        icon = Icons.AutoMirrored.Filled.MenuBook,
        onClick = onNavigateHadith
      )
    }
    item {
      MoreTile(
        title = AppStrings.mamoAiTitle(isArabic),
        subtitle = if (isArabic) "مساعد إسلامي ذكي موثق بالمصادر الشرعية" else "Source-cited Islamic AI assistant",
        icon = Icons.Filled.AutoAwesome,
        onClick = onNavigateAi
      )
    }
    item {
      MoreTile(
        title = AppStrings.islamicContent(isArabic),
        subtitle = if (isArabic) "قصص الأنبياء، السيرة، أسماء الله الحسنى، الرقية، رمضان" else "Prophets, Seerah, 99 Names, Ruqyah, Ramadan",
        icon = Icons.Filled.Mosque,
        onClick = onNavigateIslamicContent
      )
    }
    item {
      MoreTile(
        title = AppStrings.mamoPro(isArabic),
        subtitle = if (isArabic) "تفعيل رموز PRO واستعادة ومزامنة الاشتراك" else "Activate PRO codes & restore entitlement",
        icon = Icons.Filled.WorkspacePremium,
        onClick = onNavigatePro
      )
    }
    if (!isVerifiedAdmin && pendingAdminInvite != null) {
      item {
        AdminInviteClaimCard(
          isArabic = isArabic,
          invite = pendingAdminInvite,
          isBusy = isClaimingAdmin,
          errorMessage = adminClaimError,
          onSubmitKey = onClaimAdminInvite
        )
      }
    }
    if (isVerifiedAdmin) {
      item {
        MoreTile(
          title = AppStrings.adminDashboard(isArabic),
          subtitle = if (isArabic) "لوحة إدارة التطبيق الشاملة (البرو، المشرفون، الإشعارات)" else "Server-verified Comprehensive Admin Console",
          icon = Icons.Filled.AdminPanelSettings,
          onClick = onNavigateAdmin
        )
      }
    }
    item { Spacer(modifier = Modifier.height(76.dp)) }
  }
}

@Composable
private fun MoreTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.fillMaxWidth().clickable { onClick() },
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(2.dp)
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}
