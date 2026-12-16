package com.notdefterim.app.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.notdefterim.app.data.local.ThemePreferences
import com.notdefterim.app.data.local.AppPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.notdefterim.app.ui.notelist.NoteListScreen
import com.notdefterim.app.ui.passwords.PasswordListScreen
import androidx.compose.ui.res.stringResource
import com.notdefterim.app.R

@Composable
fun HomeScreen(
    themePreferences: ThemePreferences,
    appPreferences: AppPreferences,
    systemDark: Boolean,
    onNoteClick: (Long) -> Unit,
    onNewNoteClick: (Long?) -> Unit,
    onSettingsClick: () -> Unit,
    initialShortcutAction: String? = null,
    modifier: Modifier = Modifier
) {
    val initialTab = remember {
        if (initialShortcutAction == "com.notdefterim.app.ACTION_ADD_PASSWORD") 1
        else when (appPreferences.startupBehavior.value) {
            1 -> 0 // Notlarım
            2 -> 1 // Parolalarım
            else -> appPreferences.lastOpenedTab.value // En son açılan
        }
    }
    // Kullanıcı kararı: Notlarım'da iki yöne kaydırma da Parolalarım'ı açar, Parolalarım'da sola kaydırma
    // Notlarım'a döner. Bunun için sayfalar döngüsel: çift sayfa Notlarım, tek sayfa Parolalarım; her kaydırma
    // diğer sekmeye geçer. Ters dizilim (reverseLayout) sekmeye dokununca eski kayma yönünü korur.
    val pagerState = rememberPagerState(initialPage = LOOP_START_PAGE + initialTab) { LOOP_PAGE_COUNT }
    val coroutineScope = rememberCoroutineScope()

    // Kaydırarak ya da sekmeye dokunarak geçilen sayfa "en son açılan" olarak kaydedilir
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.drop(1).collect { appPreferences.setLastOpenedTab(it % 2) }
    }

    val userDarkTheme by themePreferences.isDarkTheme.collectAsStateWithLifecycle()
    val isDark = userDarkTheme ?: systemDark

    Column(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        // Üst Kısım: Segmented Control ve Ayarlar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 8.dp, start = 8.dp, end = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.weight(1f))
            SegmentedControl(
                selectedTab = pagerState.currentPage % 2,
                onTabSelected = { tab ->
                    val current = pagerState.currentPage
                    if (tab != current % 2) {
                        // Notlarım'dan Parolalarım'a bir ileri, geri dönüşte bir geri (eski kayma yönü)
                        coroutineScope.launch { pagerState.animateScrollToPage(if (tab == 1) current + 1 else current - 1) }
                    }
                },
                modifier = Modifier.weight(5f)
            )
            Row(
                modifier = Modifier.weight(2f),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { themePreferences.toggleTheme(systemDark) },
                    modifier = Modifier.offset(x = 8.dp) // Ayarlar ikonuna yaklaştırır
                ) {
                    Icon(
                        imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = stringResource(R.string.toggle_theme),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(onClick = onSettingsClick) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.settings),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // İçerik Geçişi
        HorizontalPager(
            state = pagerState,
            reverseLayout = true,
            // Yandaki sayfalar hazır tutulur; yoksa her geçişte öteki sekme sıfırdan kuruluyor ve
            // geçişin başında takılıyordu
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (page % 2) {
                0 -> NoteListScreen(
                    onNoteClick = onNoteClick,
                    onNewNoteClick = onNewNoteClick,
                    hideTopBar = true
                )
                1 -> PasswordListScreen(
                    hideTopBar = true,
                    isActive = pagerState.settledPage == page,
                    initialShowAddDialog = (initialShortcutAction == "com.notdefterim.app.ACTION_ADD_PASSWORD")
                )
            }
        }
    }
}

/** Döngüsel sayfa sayısı; ortadan başlanır, uçlara kaydırarak ulaşmak pratikte mümkün değil */
private const val LOOP_PAGE_COUNT = 100_000
private const val LOOP_START_PAGE = LOOP_PAGE_COUNT / 2 // çift: Notlarım

@Composable
fun SegmentedControl(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf(stringResource(R.string.my_notes), stringResource(R.string.passwords_title))
    val bgColor = MaterialTheme.colorScheme.surfaceVariant
    val selectedColor = MaterialTheme.colorScheme.primary
    val unselectedColor = Color.Transparent

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(bgColor)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            tabs.forEachIndexed { index, title ->
                val isSelected = selectedTab == index
                val tabBgColor by animateColorAsState(if (isSelected) selectedColor else unselectedColor, label = "tabBg")
                val textColor by animateColorAsState(if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, label = "tabText")

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(tabBgColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onTabSelected(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = textColor
                    )
                }
            }
        }
    }
}
