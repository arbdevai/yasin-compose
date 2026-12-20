package com.alquran.pro.ui.tasbih

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alquran.pro.ui.theme.YasinArabFamily
import com.alquran.pro.ui.theme.YasinColors
import com.alquran.pro.ui.theme.YasinSansFamily
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.util.Locale
import kotlin.math.min

/**
 * Menu Tasbih Digital 1:1 dari web Sahalarbani/yasin/tasbih/
 * (index.html + style.css). Urutan web dipertahankan: top-nav
 * (jam + kunci + gear) dulu, baru hero — top-nav yang kena jarak
 * atas Scaffold inset + 2dp, tanpa statusBarsPadding/TopBar.
 *
 * Zen Mode menyembunyikan top-nav, hero, preset, dan controls persis
 * CSS web; kartu riwayat TIDAK disembunyikan web, jadi tetap tampil
 * di sini juga. Counter membesar (scale 1.1) dan geser ke bawah,
 * tombol "Keluar Zen Mode" pill di bawah.
 */

// style.css body.night: --progress-bg #2C2C2E, --divider
// rgba(84,84,88,0.65), --text-sec #EBEBF5.
internal val TasbihProgressBg = Color(0xFF2C2C2E)
internal val TasbihDivider = Color(0xA6545458)
internal val TasbihTextSec = Color(0xFFEBEBF5)
internal val TasbihDangerSoft = Color(0x26FF3B30) // rgba(255,59,48,0.15)

@Composable
fun TasbihScreen(
    viewModel: TasbihViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var customOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var fullHistoryOpen by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(YasinColors.DarkBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 2.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 400.dp)
                    .fillMaxWidth()
            ) {
                if (!state.isZenMode) {
                    TasbihTopNav(
                        isLocked = state.isLocked,
                        onLockClick = { viewModel.toggleLock() },
                        onSettingsClick = { settingsOpen = true }
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    TasbihHero(state = state)
                    Spacer(modifier = Modifier.height(16.dp))
                    TasbihPresetPills(
                        state = state,
                        onPresetClick = { preset ->
                            viewModel.setMode(preset.name, preset.target)
                        },
                        onCustomClick = { customOpen = true }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                TasbihCounterButton(
                    state = state,
                    onClick = { viewModel.incrementCount() }
                )

                if (!state.isZenMode) {
                    Spacer(modifier = Modifier.height(20.dp))
                    TasbihResetButton(onClick = { viewModel.manualReset() })
                    Spacer(modifier = Modifier.height(20.dp))
                } else {
                    Spacer(modifier = Modifier.height(20.dp))
                }

                // Kartu riwayat tetap tampil di Zen Mode (persis web).
                TasbihHistoryCard(
                    recentHistory = state.recentHistory,
                    onClearClick = { viewModel.clearRecentHistory() }
                )
            }
        }

        // Toast pill di atas tengah, 3 detik (showToast web).
        AnimatedVisibility(
            visible = state.toast != null,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .shadow(10.dp, RoundedCornerShape(30.dp))
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color(0xF22C2C2E))
                    .padding(horizontal = 30.dp, vertical = 15.dp)
            ) {
                Text(
                    text = state.toast ?: "",
                    fontFamily = YasinSansFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Tombol keluar Zen Mode: pill tetap di bawah (web bottom 40px,
        // di sini di atas tab bar bawah aplikasi).
        if (state.isZenMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
                    .shadow(10.dp, RoundedCornerShape(30.dp))
                    .clip(RoundedCornerShape(30.dp))
                    .background(YasinColors.DarkCard)
                    .clickable { viewModel.toggleZen() }
                    .padding(horizontal = 30.dp, vertical = 15.dp)
            ) {
                Text(
                    text = "Keluar Zen Mode",
                    fontFamily = YasinSansFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = YasinColors.AccentOrange
                )
            }
        }
    }

    if (customOpen) {
        TasbihCustomDialog(
            currentTarget = state.target,
            onDismiss = { customOpen = false },
            onSave = { name, amount ->
                if (viewModel.saveCustomTarget(name, amount)) {
                    customOpen = false
                    true
                } else {
                    false
                }
            }
        )
    }

    if (settingsOpen) {
        TasbihSettingsDialog(
            state = state,
            onToggleSound = { viewModel.toggleSound() },
            onToggleVibrate = { viewModel.toggleVibrate() },
            onToggleZen = {
                viewModel.toggleZen()
                // toggleZenSetting web menutup modal saat masuk Zen.
                if (!state.isZenMode) settingsOpen = false
            },
            onOpenFullHistory = {
                settingsOpen = false
                fullHistoryOpen = true
            },
            onDismiss = { settingsOpen = false }
        )
    }

    if (fullHistoryOpen) {
        TasbihFullHistoryDialog(
            fullHistory = state.fullHistory,
            onClearAll = { viewModel.clearAllHistory() },
            onDismiss = { fullHistoryOpen = false }
        )
    }
}

// .top-nav: jam 24px kiri, kanan tombol bulat 42px kunci + gear.
@Composable
private fun TasbihTopNav(
    isLocked: Boolean,
    onLockClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    var clock by remember { mutableStateOf(currentClockText()) }
    LaunchedEffect(Unit) {
        while (true) {
            clock = currentClockText()
            delay(250)
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = clock,
            fontFamily = YasinSansFamily,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp,
            color = YasinColors.DarkText
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TasbihIconButton(
                locked = isLocked,
                onClick = onLockClick
            )
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(YasinColors.DarkCard)
                    .clickable { onSettingsClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Pengaturan",
                    modifier = Modifier.size(20.dp),
                    tint = YasinColors.DarkText
                )
            }
        }
    }
}

@Composable
private fun TasbihIconButton(locked: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        label = "lockScale"
    )
    Box(
        modifier = Modifier
            .size(42.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(if (locked) TasbihDangerSoft else YasinColors.DarkCard)
            .clickable(
                interactionSource = interaction,
                indication = null
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (locked) Icons.Filled.Lock else Icons.Filled.LockOpen,
            contentDescription = if (locked) "Buka kunci layar" else "Kunci layar",
            modifier = Modifier.size(20.dp),
            tint = if (locked) YasinColors.Red else YasinColors.DarkText
        )
    }
}

private fun currentClockText(): String {
    val now = LocalTime.now()
    return String.format(
        Locale.US,
        "%02d:%02d:%02d",
        now.hour,
        now.minute,
        now.second
    )
}

// .tasbih-hero: min-height 132, radius 24, padding 17, gradient
// feature, watermark ۞ 7rem, kicker 11px, judul 25px/800,
// teks 13px, status 12px.
@Composable
private fun TasbihHero(state: TasbihUiState) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 132.dp)
            .shadow(12.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(YasinColors.FeatureGradient)
            .padding(17.dp)
    ) {
        Text(
            text = "۞",
            fontFamily = YasinArabFamily,
            fontSize = 112.sp,
            color = Color(0x24FFFFFF),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 12.dp, y = 40.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 98.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = Color(0xBDFFFFFF)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "DZIKIR HARIAN",
                        fontFamily = YasinSansFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = Color(0xBDFFFFFF)
                    )
                }
                Text(
                    text = state.modeName,
                    fontFamily = YasinSansFamily,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1).sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
                Text(
                    text = "Jaga ritme dzikir dengan target yang sederhana dan fokus.",
                    fontFamily = YasinSansFamily,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = Color(0xCCFFFFFF),
                    modifier = Modifier.widthIn(max = 270.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Hexagon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = Color(0xB8FFFFFF)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${state.count} dari ${state.target} hitungan",
                    fontFamily = YasinSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xB8FFFFFF)
                )
            }
        }
    }
}

// .preset-container + .preset-pill: scroll horizontal, pill radius 20
// padding 10x18, aktif oranye solid teks putih.
@Composable
private fun TasbihPresetPills(
    state: TasbihUiState,
    onPresetClick: (TasbihPreset) -> Unit,
    onCustomClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        for (preset in TasbihPresets) {
            TasbihPill(
                label = "${preset.name} (${preset.target})",
                active = state.activePreset == preset,
                onClick = { onPresetClick(preset) }
            )
        }
        TasbihPill(
            label = state.customPillLabel,
            active = state.activePreset == null,
            onClick = onCustomClick
        )
    }
}

@Composable
private fun TasbihPill(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (active) YasinColors.AccentOrange else YasinColors.DarkCard
            )
            .border(
                width = 1.dp,
                color = if (active) YasinColors.AccentOrange else TasbihDivider,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            fontFamily = YasinSansFamily,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) Color.White else TasbihTextSec,
            maxLines = 1
        )
    }
}

// .center-container + .progress-ring 320px + .massive-btn 290px:
// ring conic oranye sebesar count/target %, tombol dalam kartu,
// angka 85px/700, label target oranye 16px, tekan scale 0.95.
@Composable
private fun TasbihCounterButton(
    state: TasbihUiState,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && !state.isLocked) 0.95f else 1f,
        label = "counterPressScale"
    )
    val animatedPercent by animateFloatAsState(
        targetValue = state.progressPercent,
        label = "counterProgress"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                top = if (state.isZenMode) 100.dp else 10.dp,
                bottom = 30.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        // Layar sempit: ring menyusut mengikuti lebar, proporsi
        // ring:tombol (320:290) dipertahankan.
        val maxRing = if (state.isZenMode) {
            min(320f, maxWidth.value / 1.1f)
        } else {
            min(320f, maxWidth.value)
        }
        val ringSize = maxRing.dp
        val buttonSize = (maxRing - 30f).coerceAtLeast(120f).dp

        Box(
            modifier = Modifier
                .size(ringSize)
                .graphicsLayer {
                    if (state.isZenMode) {
                        scaleX = 1.1f
                        scaleY = 1.1f
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 15.dp.toPx()
                val inset = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                drawArc(
                    color = TasbihProgressBg,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                )
                if (animatedPercent > 0f) {
                    drawArc(
                        color = YasinColors.AccentOrange,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedPercent / 100f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(buttonSize)
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .alpha(if (state.isLocked) 0.8f else 1f)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        if (pressed && !state.isLocked) {
                            TasbihProgressBg
                        } else {
                            YasinColors.DarkCard
                        }
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = !state.isLocked
                    ) { onClick() },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val countText = state.count.toString()
                    Text(
                        text = countText,
                        fontFamily = YasinSansFamily,
                        fontSize = when {
                            countText.length <= 3 -> 85.sp
                            countText.length == 4 -> 68.sp
                            countText.length == 5 -> 56.sp
                            else -> 46.sp
                        },
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-2).sp,
                        color = YasinColors.DarkText,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                    Text(
                        text = "Target: ${state.target}",
                        fontFamily = YasinSansFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = YasinColors.AccentOrange,
                        modifier = Modifier.padding(top = 5.dp)
                    )
                }
            }
        }
    }
}

// .controls .btn.reset: lebar penuh, radius 20, teks merah.
@Composable
private fun TasbihResetButton(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        label = "resetScale"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(4.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(YasinColors.DarkCard)
            .clickable(
                interactionSource = interaction,
                indication = null
            ) { onClick() }
            .padding(vertical = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Reset Manual",
            fontFamily = YasinSansFamily,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = YasinColors.Red
        )
    }
}

// .history-card: header "Riwayat Terakhir" + tombol Bersihkan
// merah-soft; daftar "{amount}x ({mode})" kiri, jam kanan, divider.
@Composable
private fun TasbihHistoryCard(
    recentHistory: List<TasbihHistoryEntry>,
    onClearClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Riwayat Terakhir",
                fontFamily = YasinSansFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = YasinColors.DarkText
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(TasbihDangerSoft)
                    .clickable { onClearClick() }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = YasinColors.Red
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Bersihkan",
                    fontFamily = YasinSansFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = YasinColors.Red
                )
            }
        }
        Spacer(modifier = Modifier.height(15.dp))
        recentHistory.forEachIndexed { index, entry ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${entry.amount}x (${entry.mode})",
                    fontFamily = YasinSansFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = YasinColors.DarkText,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = entry.time,
                    fontFamily = YasinSansFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = YasinColors.DarkText
                )
            }
            if (index != recentHistory.lastIndex) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(TasbihDivider)
                )
            }
        }
    }
}
