package com.marjinalbaykus.bulten.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.marjinalbaykus.bulten.data.Bulletin
import com.marjinalbaykus.bulten.data.Index
import com.marjinalbaykus.bulten.data.Repo
import com.marjinalbaykus.bulten.data.Topics

/** Türkçe harf ve büyük/küçük farkını yok sayan arama için: "Güler" ile "guler" eşleşir. */
internal fun norm(s: String): String {
    val sb = StringBuilder(s.length)
    for (c in s.lowercase(java.util.Locale.forLanguageTag("tr-TR"))) {
        sb.append(
            when (c) {
                'ç' -> 'c'; 'ğ' -> 'g'; 'ı' -> 'i'; 'ö' -> 'o'; 'ş' -> 's'; 'ü' -> 'u'; 'â' -> 'a'; 'î' -> 'i'; 'û' -> 'u'
                else -> c
            },
        )
    }
    return sb.toString()
}

/** Her kelime, metinde bir kelimenin başında geçmeli: "arda" -> "Arda", "Arda'nın" eşleşir, "katlarda" eşleşmez. */
internal fun wordMatchers(query: String): List<Regex> =
    norm(query).split(' ').map { it.trim() }.filter { it.length >= 2 }
        .map { Regex("""(^|[^\p{L}\p{N}])""" + Regex.escape(it)) }

data class SearchHit(val date: String, val item: Item)

/** Tüm kelimeleri içeren haberler; yeni tarihli ve önemli olanlar önce. */
internal fun searchBulletins(bulletins: List<Bulletin>, query: String): List<SearchHit> {
    val words = wordMatchers(query)
    if (words.isEmpty()) return emptyList()
    val hits = mutableListOf<SearchHit>()
    for (b in bulletins) for (t in b.topics) for (st in t.stories) {
        val hay = norm(listOf(t.title, st.title, st.headline, st.detail, st.keyPoints.joinToString(" ")).joinToString(" "))
        if (words.all { it.containsMatchIn(hay) }) hits += SearchHit(b.date, Item(t, st, b.date))
    }
    return hits.sortedWith(compareByDescending<SearchHit> { it.date }.thenByDescending { it.item.story.importance })
}

/**
 * Geçmiş sekmesi: en üstte arama (telefondaki bültenlerde, yazdıkça), arama boşken "Tarih seç" ve tarihe göre liste.
 * Bir tarihe dokununca o bülten bu sekmenin içinde açılır (onOpenDate), bir sonuca dokununca haber detayı açılır.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    index: Index?,
    repo: Repo,
    topics: Topics?,
    query: String,
    onQuery: (String) -> Unit,
    onOpenDate: (String) -> Unit,
    onOpenItem: (Item) -> Unit,
    listState: LazyListState,
    padding: PaddingValues,
) {
    if (index == null) {
        Centered { CircularProgressIndicator() }
        return
    }
    val keyboard = LocalSoftwareKeyboardController.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    var picking by remember { mutableStateOf(false) }
    var bulletins by remember { mutableStateOf(repo.bulletinCache) }
    val searching = query.trim().length >= 2

    // Geçmiş bültenler ilk aramada bir kez indirilir (eskiler telefonda saklanır), arama telefonda yapılır.
    LaunchedEffect(searching) {
        if (searching && bulletins == null) {
            runCatching { repo.allBulletins(index.bulletins) }.onSuccess {
                repo.bulletinCache = it
                bulletins = it
            }.onFailure { bulletins = emptyList() }
        }
    }
    // Silinmiş konuların haberleri ve güncel başlık adları Akış'taki gibi uygulanır
    val shown = remember(bulletins, topics) { bulletins?.map { it.withTopics(topics) } }
    val hits = remember(query, shown) { shown?.let { searchBulletins(it, query) } ?: emptyList() }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 4.dp,
            bottom = padding.calculateBottomPadding() + 32.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQuery,
                leadingIcon = { Icon(AppIcons.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                modifier = Modifier.keepAboveKeyboard().fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                singleLine = true,
            )
        }
        if (searching) {
            item {
                SectionTitle(
                    when {
                        bulletins == null -> "Bültenler yükleniyor..."
                        hits.isEmpty() -> "Bültenlerde sonuç yok"
                        else -> "Bültenlerde ${hits.size} sonuç"
                    },
                )
            }
            items(hits.take(100), key = { "${it.date}-${it.item.story.sid}" }) { h ->
                Column(Modifier.fillMaxWidth().clickable { onOpenItem(h.item) }.padding(vertical = 9.dp)) {
                    Text("${trDate(h.date, short = true)} · ${h.item.topic.title}",
                        style = MaterialTheme.typography.labelSmall, color = muted)
                    Text(h.item.story.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(h.item.story.headline, style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 2)
                }
                HorizontalDivider()
            }
        } else {
            item {
                FilledTonalButton(
                    onClick = { keyboard?.hide(); picking = true },
                    enabled = index.bulletins.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                ) { Text("Tarih seç") }
            }
            items(index.bulletins, key = { it.date }) { b ->
                Row(
                    Modifier.fillMaxWidth().clickable { onOpenDate(b.date) }.padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(trDate(b.date, short = true), style = MaterialTheme.typography.bodyLarge)
                    Text("${b.count} haber", color = muted)
                }
                HorizontalDivider()
            }
        }
    }

    if (picking) {
        val utc = java.time.ZoneOffset.UTC
        val days = remember(index) {
            index.bulletins.mapNotNull { runCatching { java.time.LocalDate.parse(it.date) }.getOrNull() }.toSet()
        }
        val newest = days.maxOrNull() ?: java.time.LocalDate.now()
        val oldest = days.minOrNull() ?: newest
        val state = androidx.compose.material3.rememberDatePickerState(
            initialDisplayedMonthMillis = newest.atStartOfDay(utc).toInstant().toEpochMilli(),
            yearRange = oldest.year..newest.year,
            selectableDates = object : androidx.compose.material3.SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    java.time.Instant.ofEpochMilli(utcTimeMillis).atZone(utc).toLocalDate() in days
            },
        )
        // Bir güne dokununca diyalog kapanır ve o günün bülteni açılır
        LaunchedEffect(state.selectedDateMillis) {
            state.selectedDateMillis?.let {
                picking = false
                onOpenDate(java.time.Instant.ofEpochMilli(it).atZone(utc).toLocalDate().toString())
            }
        }
        androidx.compose.material3.DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Kapat") } },
        ) {
            androidx.compose.material3.DatePicker(
                state = state,
                title = { Text("Hangi günün bülteni?", modifier = Modifier.padding(start = 24.dp, top = 16.dp)) },
                headline = {
                    Text("Bülteni olan bir güne dokun", style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 24.dp, end = 12.dp, bottom = 12.dp))
                },
                showModeToggle = false,
            )
        }
    }
}
