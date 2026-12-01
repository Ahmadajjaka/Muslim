package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.R
import com.example.data.local.LocalAppSettings
import com.example.data.local.OfflinePreloadState
import com.example.data.model.AdminInviteItem
import com.example.data.model.AnnouncementItem
import com.example.data.model.UserProfile
import com.example.data.repository.DailyInspirationSnapshot
import com.example.ui.components.DailyAdviceCard
import com.example.ui.components.DailyHadithCard
import com.example.ui.components.InlineVoiceMicButton
import com.example.ui.components.MasjidAlHaramHomeCard
import com.example.ui.components.OfflineDatabasePreloadCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MamoAppThemeStyle
import com.example.ui.theme.MamoThemeExtras
import com.example.ui.viewmodel.AudioPlayerUiState
import com.example.ui.viewmodel.PrayerQiblaUiState
import com.example.util.AppStrings
import com.example.util.HaramImageState

@Composable
fun HomeScreen(
  isArabic: Boolean,
  isDarkTheme: Boolean,
  isGuestMode: Boolean,
  isVerifiedAdmin: Boolean,
  userProfile: UserProfile?,
  localSettings: LocalAppSettings,
  prayerState: PrayerQiblaUiState,
  audioState: AudioPlayerUiState,
  announcements: List<AnnouncementItem>,
  morningAdhkarCount: Int,
  onToggleTheme: () -> Unit,
  onToggleLanguage: () -> Unit,
  onOpenQuranSurah: (Int) -> Unit,
  onOpenMushafPage: (Int) -> Unit,
  onSelectKhatmahDays: (Int) -> Unit,
  onCompleteKhatmah: () -> Unit,
  onToggleDailyReminder: (Boolean) -> Unit,
  onResumeAudio: () -> Unit,
  onNavigateAudio: () -> Unit,
  onNavigatePrayers: () -> Unit,
  onNavigateAdhkar: () -> Unit,
  onNavigateHadith: () -> Unit,
  onNavigateAi: () -> Unit,
  onNavigateIslamicContent: () -> Unit,
  onNavigatePro: () -> Unit,
  onNavigateAdmin: () -> Unit,
  onSignOut: () -> Unit,
  selectedThemeStyle: MamoAppThemeStyle = MamoAppThemeStyle.EMERALD_GOLD_LIGHT,
  onSelectThemeStyle: (MamoAppThemeStyle) -> Unit = {},
  onNavigateCounter: () -> Unit = {},
  preloadState: OfflinePreloadState = OfflinePreloadState(),
  autoPreloadEnabled: Boolean = true,
  onToggleAutoPreload: (Boolean) -> Unit = {},
  onStartFullPreload: () -> Unit = {},
  haramImageState: HaramImageState = HaramImageState(),
  onRefreshHaramImage: () -> Unit = {},
  dailyInspiration: DailyInspirationSnapshot = DailyInspirationSnapshot(),
  onToggleDailyAdviceApplied: (String) -> Unit = {},
  onSyncLargeHadithDatabase: () -> Unit = {},
  pendingAdminInvite: AdminInviteItem? = null,
  isClaimingAdmin: Boolean = false,
  adminClaimError: String? = null,
  onClaimAdminInvite: (String) -> Unit = {},
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false
) {
  val extras = MamoThemeExtras.colors
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // Top Brand Header + Theme / Language toggles
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "MAMO ISLAM",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
          )
          Text(
            text = if (isArabic) {
              if (isGuestMode) "وضع الضيف (تخزين محلي) • إدارة أحمد نوار المامو"
              else "مرحباً ${userProfile?.displayName ?: "بك"} • إدارة أحمد نوار المامو"
            } else {
              if (isGuestMode) "Guest Mode (Local Storage) • MAMO"
              else "Welcome ${userProfile?.displayName ?: ""} • Managed by Ahmed Nawar Al-Mamo"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          InlineVoiceMicButton(
            tagSuffix = "home",
            isListeningHere = isVoiceListeningHere,
            onClick = onVoiceMicClick,
            contentDescriptionText = if (isArabic) "المساعد الصوتي" else "Voice Assistant"
          )
          IconButton(
            onClick = onToggleTheme,
            modifier = Modifier.testTag("home_theme_toggle")
          ) {
            Icon(
              imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
              contentDescription = if (isArabic) "تبديل المظهر" else "Toggle theme"
            )
          }
          IconButton(
            onClick = onToggleLanguage,
            modifier = Modifier.testTag("home_language_toggle")
          ) {
            Icon(
              imageVector = Icons.Filled.Language,
              contentDescription = if (isArabic) "تغيير اللغة" else "Switch language"
            )
          }
        }
      }
    }

    // 3D Multi-Theme Selector Strip
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = if (isArabic) "ثيمات ثلاثية الأبعاد 3D" else "3D App Themes",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("theme_selector_strip"),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          MamoAppThemeStyle.entries.forEach { style ->
            val selected = style == selectedThemeStyle
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
              shadowElevation = if (selected) 8.dp else 3.dp,
              border = BorderStroke(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) extras.goldAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
              ),
              modifier = Modifier
                .clickable { onSelectThemeStyle(style) }
                .testTag("theme_option_${style.id}")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                      Brush.linearGradient(
                        listOf(style.previewPrimary, style.previewSecondary)
                      )
                    )
                    .border(1.5.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                )
                Text(
                  text = if (isArabic) style.labelAr else style.labelEn,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
              }
            }
          }
        }
      }
    }

    // Dynamic Mosque Showcase Card (updates automatically across every prayer timing & timezone change)
    item {
      MasjidAlHaramHomeCard(
        isArabic = isArabic,
        haramImageState = haramImageState,
        prayerTimes = prayerState.prayerTimes,
        timeZoneId = prayerState.timeZoneId,
        cityLabel = prayerState.cityLabel,
        nextPrayerNameAr = prayerState.nextPrayerNameAr,
        countdownText = prayerState.countdownText,
        onClickCard = {
          if (!haramImageState.isCachedPermanently) onRefreshHaramImage()
          onNavigatePrayers()
        }
      )
    }

    // Hero Banner with Next Prayer Countdown (3D Elevated Frame)
    item {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("home_prayer_hero_card")
          .clickable { onNavigatePrayers() },
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.5.dp, extras.goldAccent.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
      ) {
        Box(modifier = Modifier.height(195.dp)) {
          Image(
            painter = painterResource(id = R.drawable.img_islamic_hero_banner),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.horizontalGradient(
                  colors = listOf(
                    extras.deepEmeraldBanner.copy(alpha = 0.92f),
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.74f)
                  )
                )
              )
          )
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Surface(
                color = ChampagneGold.copy(alpha = 0.22f),
                shape = RoundedCornerShape(50)
              ) {
                Text(
                  text = if (isArabic) {
                    prayerState.prayerTimes?.hijriDateAr ?: "التقويم الهجري"
                  } else {
                    prayerState.prayerTimes?.hijriDateEn ?: "Hijri Calendar"
                  },
                  color = ChampagneGoldBright,
                  style = MaterialTheme.typography.labelLarge,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
              }
              Text(
                text = prayerState.cityLabel,
                color = Color.White,
                style = MaterialTheme.typography.labelLarge
              )
            }

            Column {
              Text(
                text = if (isArabic) {
                  "الصلاة القادمة: ${prayerState.nextPrayerNameAr}"
                } else {
                  "Next Prayer: ${prayerState.nextPrayerNameAr}"
                },
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.9f)
              )
              Text(
                text = prayerState.countdownText,
                style = MaterialTheme.typography.displayLarge,
                color = ChampagneGoldBright
              )
            }
          }
        }
      }
    }

    // Daily Islamic Advice (Rotates Daily, Never Repeats)
    if (dailyInspiration.dailyAdvice != null) {
      item {
        DailyAdviceCard(
          isArabic = isArabic,
          snapshot = dailyInspiration,
          onToggleApplied = onToggleDailyAdviceApplied
        )
      }
    }

    // Daily Authentic Hadith (Rotates Daily from Large Authentic Pool, Never Repeats)
    if (dailyInspiration.dailyHadith != null) {
      item {
        DailyHadithCard(
          isArabic = isArabic,
          snapshot = dailyInspiration,
          onSyncLargeHadithDatabase = onSyncLargeHadithDatabase,
          onOpenHadithLibrary = onNavigateHadith
        )
      }
    }

    // Active Admin Announcements
    if (announcements.isNotEmpty()) {
      item {
        val ann = announcements.first()
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              Icons.Filled.Campaign,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = ann.titleAr,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
              )
              Text(
                text = ann.bodyAr,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
              )
            }
          }
        }
      }
    }

    // Resume Reading & Listening Row
    item {
      val lastSurah = localSettings.lastSurah.coerceAtLeast(userProfile?.lastSurah ?: 1)
      val lastAyah = localSettings.lastAyah.coerceAtLeast(userProfile?.lastAyah ?: 1)
      val lastPage = localSettings.lastPage.coerceIn(1, 604)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Card(
          modifier = Modifier
            .weight(1f)
            .testTag("home_resume_reading_card")
            .clickable { onOpenMushafPage(lastPage) },
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.45f)),
          elevation = CardDefaults.cardElevation(6.dp)
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Icon(
              Icons.AutoMirrored.Filled.MenuBook,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = AppStrings.resumeReading(isArabic),
              style = MaterialTheme.typography.titleMedium
            )
            Text(
              text = if (isArabic) "ص $lastPage • سورة $lastSurah • آية $lastAyah" else "P.$lastPage • Surah $lastSurah:$lastAyah",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }

        Card(
          modifier = Modifier
            .weight(1f)
            .testTag("home_resume_audio_card")
            .clickable { onResumeAudio() },
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.45f)),
          elevation = CardDefaults.cardElevation(6.dp)
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Icon(
              Icons.Filled.PlayArrow,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = AppStrings.resumeListening(isArabic),
              style = MaterialTheme.typography.titleMedium
            )
            Text(
              text = "${audioState.currentSurahNameAr} • ${audioState.currentReciter?.nameAr ?: ""}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }

    // Daily Adhkar Progress Card
    item {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("home_adhkar_card")
          .clickable { onNavigateAdhkar() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = AppStrings.adhkarTasbeeh(isArabic),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
              text = "$morningAdhkarCount / 5",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          LinearProgressIndicator(
            progress = { (morningAdhkarCount / 5f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp)
          )
        }
      }
    }

    // Dedicated Real-Feel 3D Electronic Counter Entry Card
    item {
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("home_open_counter_card")
          .clickable { onNavigateCounter() },
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, extras.goldAccent.copy(alpha = 0.72f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(
              Brush.horizontalGradient(
                listOf(
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                  MaterialTheme.colorScheme.surface
                )
              )
            )
            .padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.primary,
              shadowElevation = 6.dp,
              border = BorderStroke(1.5.dp, extras.goldAccent),
              modifier = Modifier.size(50.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.TouchApp, contentDescription = null, tint = Color.White)
              }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = if (isArabic) "العدّادة الإلكترونية الحقيقية 3D" else "Real 3D Electronic Counter",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
              )
              Text(
                text = if (isArabic) {
                  "واجهة مستقلة باهتزاز حقيقي وإضاءة LCD • المجموع: ${localSettings.tasbeehTotal}"
                } else {
                  "Dedicated tactile counter with vibration • Total: ${localSettings.tasbeehTotal}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
          Icon(
            Icons.Filled.PlayArrow,
            contentDescription = if (isArabic) "فتح العدّادة" else "Open Counter",
            tint = extras.goldAccent
          )
        }
      }
    }

    // Khatmah & Daily Reading Stats Card
    item {
      KhatmahTrackerCard(
        isArabic = isArabic,
        settings = localSettings,
        onOpenMushafPage = onOpenMushafPage,
        onSelectTargetDays = onSelectKhatmahDays,
        onCompleteKhatmah = onCompleteKhatmah,
        onToggleDailyReminder = onToggleDailyReminder
      )
    }

    // Room Offline Preload & Adhan Status Card
    item {
      OfflineDatabasePreloadCard(
        isArabic = isArabic,
        preloadState = preloadState,
        autoPreloadEnabled = autoPreloadEnabled,
        onToggleAutoPreload = onToggleAutoPreload,
        onStartFullPreload = onStartFullPreload
      )
    }

    // Core Modules Quick Grid
    item {
      Text(
        text = if (isArabic) "أقسام MAMO ISLAM" else "MAMO ISLAM Modules",
        style = MaterialTheme.typography.titleLarge
      )
      Spacer(modifier = Modifier.height(10.dp))
      val tiles = listOf(
        Triple(if (isArabic) "العدّادة 3D الحقيقية" else "3D Counter", Icons.Filled.TouchApp, onNavigateCounter),
        Triple(if (isArabic) "مكتبة التلاوات" else "Quran Audio", Icons.Filled.Headphones, onNavigateAudio),
        Triple(AppStrings.hadithLibrary(isArabic), Icons.AutoMirrored.Filled.MenuBook, onNavigateHadith),
        Triple(AppStrings.mamoAiTitle(isArabic), Icons.Filled.AutoAwesome, onNavigateAi),
        Triple(AppStrings.islamicContent(isArabic), Icons.Filled.Mosque, onNavigateIslamicContent),
        Triple(AppStrings.qiblaCompass(isArabic), Icons.Filled.Explore, onNavigatePrayers)
      )
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(2).forEach { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            pair.forEach { (title, icon, action) ->
              QuickModuleCard(
                title = title,
                icon = icon,
                onClick = action,
                modifier = Modifier.weight(1f)
              )
            }
          }
        }
      }
    }

    // Pending Admin Invite API Key Claim Card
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

    // Verified Admin Entry Card (shown for primary & API-key-verified admins)
    if (isVerifiedAdmin) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("home_admin_portal_card")
            .clickable { onNavigateAdmin() }
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              Icons.Filled.AdminPanelSettings,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = AppStrings.adminDashboard(isArabic),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = if (isArabic) "إدارة الأدمن، ميزات وتكلفة البرو، الإشعارات، والمحتوى" else "Manage admins, Pro pricing & features, notifications & CMS",
                style = MaterialTheme.typography.bodyMedium
              )
            }
          }
        }
      }
    }

    // Account Sign-Out Footer
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        AssistChip(
          onClick = onNavigatePro,
          label = {
            Text(
              when {
                userProfile?.isPro == true -> "MAMO PRO ✓"
                isGuestMode -> if (isArabic) "وضع الضيف" else "Guest Mode"
                else -> if (isArabic) "النسخة المجانية" else "Free Plan"
              }
            )
          }
        )
        OutlinedButton(
          onClick = onSignOut,
          modifier = Modifier.testTag("home_sign_out_button")
        ) {
          Text(
            if (isGuestMode) {
              if (isArabic) "ربط حساب Google" else "Sign in with Google"
            } else {
              if (isArabic) "تسجيل الخروج" else "Sign Out"
            }
          )
        }
      }
      Spacer(modifier = Modifier.height(72.dp))
    }
  }
}

@Composable
private fun QuickModuleCard(
  title: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val extras = MamoThemeExtras.colors
  Card(
    modifier = modifier
      .height(90.dp)
      .clickable { onClick() },
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(
      1.dp,
      Brush.verticalGradient(listOf(extras.bevelHighlight, extras.goldAccent.copy(alpha = 0.45f)))
    ),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(extras.bevelHighlight.copy(alpha = 0.2f), Color.Transparent)
          )
        )
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, extras.goldAccent.copy(alpha = 0.5f)),
        modifier = Modifier.size(46.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary
          )
        }
      }
      Spacer(modifier = Modifier.width(12.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
fun AdminInviteClaimCard(
  isArabic: Boolean,
  invite: AdminInviteItem,
  isBusy: Boolean,
  errorMessage: String?,
  onSubmitKey: (String) -> Unit
) {
  var apiKeyInput by remember(invite.id) { mutableStateOf("") }
  val extras = MamoThemeExtras.colors

  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    border = BorderStroke(1.5.dp, extras.goldAccent),
    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("pending_admin_claim_card")
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Icon(
          Icons.Filled.Key,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(28.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isArabic) "دعوة انضمام كمشرف (أدمن)" else "Admin Access Invitation",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
          )
          val label = invite.labelAr?.takeIf { it.isNotBlank() }
            ?: if (isArabic) "صلاحية إدارة التطبيق" else "App Admin Access"
          Text(
            text = "${invite.email} • $label",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer
          )
        }
      }

      Text(
        text = if (isArabic) {
          "أدخل مفتاح API المخصّص لك من قاعدة البيانات لفتح لوحة تحكم التطبيق الشاملة."
        } else {
          "Enter your assigned Admin API Key to unlock the comprehensive Admin Dashboard."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onPrimaryContainer
      )

      OutlinedTextField(
        value = apiKeyInput,
        onValueChange = { apiKeyInput = it },
        label = { Text(if (isArabic) "مفتاح API للأدمن" else "Admin API Key") },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("admin_claim_apikey_input")
      )

      if (!errorMessage.isNullOrBlank()) {
        Text(
          text = errorMessage,
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.labelMedium
        )
      }

      Button(
        onClick = { onSubmitKey(apiKeyInput.trim()) },
        enabled = !isBusy && apiKeyInput.isNotBlank(),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("admin_claim_submit_button")
      ) {
        if (isBusy) {
          androidx.compose.material3.CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary
          )
          Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
          text = if (isArabic) "تفعيل وفتح لوحة التحكم" else "Verify & Unlock Admin Dashboard"
        )
      }
    }
  }
}
