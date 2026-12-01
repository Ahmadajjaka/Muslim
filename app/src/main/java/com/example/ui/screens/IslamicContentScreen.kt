package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.IslamicContentItem
import com.example.ui.components.InlineVoiceMicButton
import com.example.ui.theme.AmiriQuranFont
import com.example.util.AuthenticSeedData

@Composable
fun IslamicContentScreen(
  isArabic: Boolean,
  hijriDateAr: String,
  hijriDateEn: String,
  getSectionContent: (String) -> List<IslamicContentItem>,
  voiceSelectedSection: String? = null,
  onVoiceMicClick: () -> Unit = {},
  isVoiceListeningHere: Boolean = false
) {
  val sections = listOf(
    "prophets" to (if (isArabic) "قصص الأنبياء" else "Prophets"),
    "seerah" to (if (isArabic) "السيرة النبوية" else "Seerah"),
    "names" to (if (isArabic) "أسماء الله الحسنى" else "Names of Allah"),
    "ruqyah" to (if (isArabic) "الرقية الشرعية" else "Ruqyah"),
    "hijri" to (if (isArabic) "التقويم الهجري" else "Hijri Calendar"),
    "ramadan" to (if (isArabic) "رمضانيات" else "Ramadan")
  )
  var selectedSection by remember { mutableStateOf("prophets") }
  LaunchedEffect(voiceSelectedSection) {
    if (!voiceSelectedSection.isNullOrBlank()) {
      selectedSection = voiceSelectedSection
    }
  }

  Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
    Spacer(modifier = Modifier.height(12.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = if (isArabic) "المحتوى الإسلامي الموثوق" else "Authentic Islamic Hub",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.weight(1f)
      )
      InlineVoiceMicButton(
        tagSuffix = "islamic",
        isListeningHere = isVoiceListeningHere,
        onClick = onVoiceMicClick,
        contentDescriptionText = if (isArabic) "أمر صوتي للمحتوى الإسلامي" else "Islamic Hub Voice Command"
      )
    }
    Spacer(modifier = Modifier.height(8.dp))

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      items(sections) { (key, label) ->
        FilterChip(
          selected = selectedSection == key,
          onClick = { selectedSection = key },
          label = { Text(label) }
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
    LazyColumn(
      contentPadding = PaddingValues(vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      when (selectedSection) {
        "names" -> {
          items(AuthenticSeedData.namesOfAllah, key = { it.number }) { name ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${name.number}. ${name.nameAr}",
                    fontFamily = AmiriQuranFont,
                    fontSize = 24.sp,
                    color = MaterialTheme.colorScheme.primary
                  )
                  Text(name.meaningAr, style = MaterialTheme.typography.bodyMedium)
                }
              }
            }
          }
        }
        "hijri" -> {
          item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
              Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                Text(
                  text = if (isArabic) "التاريخ الهجري اليوم" else "Today's Hijri Date",
                  style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = if (isArabic) hijriDateAr else hijriDateEn,
                  style = MaterialTheme.typography.headlineMedium,
                  color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = "الأشهر الحرم: ذو القعدة، ذو الحجة، محرم، ورجب. وفي رمضان نزل القرآن، وفي ذي الحجة فريضة الحج وعيد الأضحى.",
                  style = MaterialTheme.typography.bodyMedium
                )
              }
            }
          }
        }
        else -> {
          val entries = getSectionContent(selectedSection)
          items(entries, key = { it.id }) { item ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
              Column(modifier = Modifier.padding(16.dp)) {
                Text(
                  text = item.titleAr,
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = item.bodyAr,
                  style = MaterialTheme.typography.bodyLarge
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = "المصدر: ${item.sourceRef}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.secondary
                )
              }
            }
          }
        }
      }
      item { Spacer(modifier = Modifier.height(76.dp)) }
    }
  }
}
