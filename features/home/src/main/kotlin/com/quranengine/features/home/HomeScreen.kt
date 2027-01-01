package com.quranengine.features.home

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quranengine.core.localization.tr
import com.quranengine.core.localization.trf
import com.quranengine.domain.qurantextkit.englishName
import com.quranengine.domain.qurantextkit.plainArabicName
import com.quranengine.model.quranannotations.LastPage
import com.quranengine.model.qurankit.Page
import com.quranengine.model.qurankit.Sura
import com.quranengine.ui.components.KhitmaCard
import com.quranengine.ui.components.KhitmaProgress
import com.quranengine.ui.components.NoorAccessory
import com.quranengine.ui.components.NoorBasicSection
import com.quranengine.ui.components.NoorListItem
import com.quranengine.ui.components.NoorSection
import com.quranengine.ui.theme.QuranTheme
import java.time.Instant

@Composable
fun HomeScreen(
    viewType: HomeViewType,
    sortOrder: SurahSortOrder,
    lastPages: List<LastPage>,
    suras: List<Sura>,
    quarters: List<QuarterItem>,
    onViewTypeChange: (HomeViewType) -> Unit,
    onToggleSortOrder: () -> Unit,
    onSelectPage: (Page) -> Unit,
    onSelectSura: (Sura) -> Unit,
    onSelectQuarter: (QuarterItem) -> Unit,
    modifier: Modifier = Modifier,
    khitma: KhitmaProgress? = null,
    isKhitmaSmall: Boolean = false,
    onKhitmaSmallChange: (Boolean) -> Unit = {},
) {
    Column(modifier = modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = viewType.ordinal,
            containerColor = QuranTheme.colors.background,
            contentColor = QuranTheme.colors.text,
        ) {
            Tab(
                selected = viewType == HomeViewType.SURAS,
                onClick = { onViewTypeChange(HomeViewType.SURAS) },
                text = { Text(tr("Suras")) },
            )
            Tab(
                selected = viewType == HomeViewType.JUZS,
                onClick = { onViewTypeChange(HomeViewType.JUZS) },
                text = { Text(tr("Juz")) },
            )
        }

        // Recent pages load after the sura list, and the list keeps "Juz 1" anchored when a
        // row is inserted above it, so the section would sit just out of view.
        val listState = rememberLazyListState()
        val hasLastPages = lastPages.isNotEmpty()
        LaunchedEffect(hasLastPages) {
            if (hasLastPages && listState.firstVisibleItemIndex in 1..2 && listState.firstVisibleItemScrollOffset == 0) {
                listState.scrollToItem(0)
            }
        }

        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            if (khitma != null) {
                item(key = "khitma") {
                    // The first page the khitma still needs, so a surah read out of
                    // turn doesn't move the reader's place; else the last page read.
                    val continueAt = khitma.nextPage?.let { next ->
                        suras.firstOrNull()?.quran?.pages?.firstOrNull { it.pageNumber == next }
                    } ?: lastPages.maxByOrNull { it.modifiedOn }?.page
                    KhitmaCard(
                        progress = khitma,
                        isSmall = isKhitmaSmall,
                        onContinueReading = continueAt?.let { page -> { onSelectPage(page) } },
                        onSmallChange = onKhitmaSmallChange,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                    )
                }
            }
            // Last pages section
            if (lastPages.isNotEmpty()) {
                item(key = "recent-pages") {
                    // The suras stay in reach: more recent pages only on request.
                    var showsAll by rememberSaveable { mutableStateOf(false) }
                    NoorSection(
                        items = if (showsAll) lastPages else lastPages.take(FEW_LAST_PAGES),
                        title = tr("Recent Pages"),
                    ) { lastPage ->
                        val sura = lastPage.page.startSura
                        NoorListItem(
                            title = "${sura.englishName()}  ${sura.plainArabicName()}",
                            subtitle = trf("Juz %s · %s", lastPage.page.startJuz.juzNumber, relativeTime(lastPage.modifiedOn)),
                            accessory = NoorAccessory.TextAccessory(trf("Page %s", lastPage.page.pageNumber)),
                            image = {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = QuranTheme.colors.secondaryText,
                                )
                            },
                            onClick = { onSelectPage(lastPage.page) },
                        )
                    }
                    if (!showsAll && lastPages.size > FEW_LAST_PAGES) {
                        TextButton(
                            onClick = { showsAll = true },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        ) {
                            Text(tr("Show all recent pages"), color = QuranTheme.mizanGold)
                        }
                    }
                }
            }

            // Content based on view type
            when (viewType) {
                HomeViewType.SURAS -> {
                    val sortedSuras = when (sortOrder) {
                        SurahSortOrder.ASCENDING -> suras
                        SurahSortOrder.DESCENDING -> suras.reversed()
                    }
                    val grouped = sortedSuras.groupBy { it.page.startJuz }
                    grouped.forEach { (juz, surasInJuz) ->
                        item(key = "juz-sura-${juz.juzNumber}") {
                            NoorSection(
                                items = surasInJuz,
                                title = trf("Juz %s", juz.juzNumber),
                            ) { sura ->
                                NoorListItem(
                                    title = "${sura.suraNumber}. ${sura.englishName()}",
                                    subtitle = if (sura.isMakki) tr("Makki") else tr("Madani"),
                                    accessory = NoorAccessory.TextAccessory(
                                        trf("Page %s", sura.page.pageNumber)
                                    ),
                                    onClick = { onSelectSura(sura) },
                                )
                            }
                        }
                    }
                }

                HomeViewType.JUZS -> {
                    val grouped = quarters.groupBy { it.localizedJuzName }
                    grouped.forEach { (juzName, quartersInJuz) ->
                        item(key = "juz-quarter-$juzName") {
                            NoorSection(
                                items = quartersInJuz,
                                title = juzName,
                            ) { quarterItem ->
                                NoorListItem(
                                    title = quarterItem.localizedName,
                                    subtitle = quarterItem.pageDescription,
                                    onClick = { onSelectQuarter(quarterItem) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** "Just now", "5 minutes ago", "Yesterday", or the date for older pages, like iOS `timeAgo()`. */
private fun relativeTime(instant: Instant): String {
    val now = System.currentTimeMillis()
    if (now - instant.toEpochMilli() < DateUtils.MINUTE_IN_MILLIS) return tr("Just now")
    return DateUtils.getRelativeTimeSpanString(instant.toEpochMilli(), now, DateUtils.MINUTE_IN_MILLIS).toString()
}

private const val FEW_LAST_PAGES = 3
