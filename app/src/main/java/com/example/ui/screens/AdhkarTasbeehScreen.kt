package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DhikrEntry
import com.example.ui.components.ElectronicCounter3D
import com.example.ui.components.InlineVoiceMicButton
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.ChampagneGoldBright
import com.example.util.AdhkarCategoryInfo
import com.example.util.AuthenticSeedData

@Composable
fun AdhkarTasbeehScreen(
  isArabic: Boolean,
  tasbeehTotal: Long,
  todayCategoryCount: (String) -> Int,
  onCompleteDhikr: (String, Int) -> Unit,
  onIncrementTasbeeh: () -> Unit,
  onResetTasbeeh: () -> Unit,
  categories: List<AdhkarCategoryInfo> = AuthenticSeedData.adhkarCategories,
  allEntries: List<DhikrEntry> = AuthenticSeedData.adhkarEntries,
  voiceSelectedCategoryId: String? = null,
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false
) {
  val effectiveCategories = categories.ifEmpty { AuthenticSeedData.adhkarCategories }
  val effectiveEntries = allEntries.ifEmpty { AuthenticSeedData.adhkarEntries }
  var selectedTab by remember { mutableIntStateOf(0) }
  var selectedCatId by remember(effectiveCategories) {
    mutableStateOf(effectiveCategories.firstOrNull()?.id ?: "morning")
  }
  LaunchedEffect(voiceSelectedCategoryId) {
    if (!voiceSelectedCategoryId.isNullOrBlank()) {
      selectedTab = 0
      selectedCatId = voiceSelectedCategoryId
    }
  }
  val haptics = LocalHapticFeedback.current

  val tasbeehPhrases = listOf(
    "سُبْحَانَ اللَّهِ",
    "الْحَمْدُ لِلَّهِ",
    "اللَّهُ أَكْبَرُ",
    "لَا إِلَٰهَ إِلَّا اللَّهُ",
    "أَسْتَغْفِرُ اللَّهَ"
  )
  var selectedPhraseIdx by remember { mutableIntStateOf(0) }

  Column(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = if (isArabic) "الأذكار والتسبيح" else "Adhkar & Tasbeeh",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
      )
      InlineVoiceMicButton(
        tagSuffix = "adhkar",
        isListeningHere = isVoiceListeningHere,
        onClick = onVoiceMicClick,
        contentDescriptionText = if (isArabic) "أمر صوتي للأذكار والتسبيح" else "Adhkar Voice Command"
      )
    }
    TabRow(selectedTabIndex = selectedTab) {
      Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = { Text(if (isArabic) "الأذكار اليومية" else "Daily Adhkar") }
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = { Text(if (isArabic) "عداد التسبيح" else "Tasbeeh Counter") }
      )
    }

    if (selectedTab == 0) {
      LazyRow(
        contentPadding = PaddingValues(14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        items(effectiveCategories, key = { it.id }) { cat ->
          FilterChip(
            selected = selectedCatId == cat.id,
            onClick = { selectedCatId = cat.id },
            label = { Text(if (isArabic) cat.titleAr else cat.titleEn) }
          )
        }
      }

      val entries = remember(selectedCatId, effectiveEntries) {
        effectiveEntries.filter { it.categoryId == selectedCatId }
      }
      val doneCount = todayCategoryCount(selectedCatId)

      Text(
        text = if (isArabic) "المكتمل اليوم: $doneCount / ${entries.size} • محفوظ في Room ✓" else "Done today: $doneCount / ${entries.size} • Room Offline ✓",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp)
      )

      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        items(entries, key = { it.id }) { dhikr ->
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCompleteDhikr(selectedCatId, entries.size)
              }
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(
                text = dhikr.textAr,
                fontFamily = AmiriQuranFont,
                fontSize = 21.sp,
                lineHeight = 36.sp
              )
              Spacer(modifier = Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = dhikr.sourceAr,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.weight(1f)
                )
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = MaterialTheme.shapes.small
                ) {
                  Text(
                    text = "${dhikr.targetCount}×",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                  )
                }
              }
            }
          }
        }
        item { Spacer(modifier = Modifier.height(76.dp)) }
      }
    } else {
      var selectedGoal by remember { mutableIntStateOf(33) }
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(tasbeehPhrases.indices.toList()) { idx ->
            FilterChip(
              selected = selectedPhraseIdx == idx,
              onClick = { selectedPhraseIdx = idx },
              label = { Text(tasbeehPhrases[idx]) }
            )
          }
        }

        Text(
          text = tasbeehPhrases[selectedPhraseIdx],
          fontFamily = AmiriQuranFont,
          fontSize = 28.sp,
          color = MaterialTheme.colorScheme.primary,
          textAlign = TextAlign.Center
        )

        ElectronicCounter3D(
          isArabic = isArabic,
          count = tasbeehTotal,
          target = selectedGoal,
          phraseTitle = tasbeehPhrases[selectedPhraseIdx],
          onIncrement = onIncrementTasbeeh,
          onReset = onResetTasbeeh,
          onSelectTarget = { selectedGoal = it },
          tapButtonTestTag = "tasbeeh_tap_circle",
          resetButtonTestTag = "tasbeeh_reset_button"
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(listOf(33, 99, 100, 1000, 0)) { goal ->
            FilterChip(
              selected = selectedGoal == goal,
              onClick = { selectedGoal = goal },
              label = {
                Text(
                  if (goal == 0) (if (isArabic) "مفتوح" else "Open")
                  else if (isArabic) "هدف $goal" else "Goal $goal"
                )
              }
            )
          }
        }
        Spacer(modifier = Modifier.height(72.dp))
      }
    }
  }
}
