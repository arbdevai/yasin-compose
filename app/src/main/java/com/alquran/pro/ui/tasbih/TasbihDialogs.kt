package com.alquran.pro.ui.tasbih

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.alquran.pro.ui.theme.YasinColors
import com.alquran.pro.ui.theme.YasinSansFamily

/**
 * Modal Tasbih 1:1 dari web tasbih/index.html: Atur Target Kustom,
 * Pengaturan, dan Database JSON Riwayat. Kotak modal web: radius 24,
 * padding 25, max-width 360, judul 20px/700 tengah.
 */

@Composable
private fun TasbihModalBox(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(YasinColors.DarkCard)
            .padding(25.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun TasbihModalTitle(text: String) {
    Text(
        text = text,
        fontFamily = YasinSansFamily,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        color = YasinColors.DarkText,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 20.dp)
    )
}

// .m-btn: padding 14, radius 14, 16px/600. cancel = bg halaman,
// save = oranye solid teks putih.
@Composable
private fun TasbihModalButton(
    label: String,
    save: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (save) YasinColors.AccentOrange else YasinColors.DarkBackground
            )
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = YasinSansFamily,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (save) Color.White else YasinColors.DarkText,
            maxLines = 1
        )
    }
}

@Composable
fun TasbihCustomDialog(
    currentTarget: Int,
    onDismiss: () -> Unit,
    onSave: (name: String, amount: String) -> Boolean
) {
    // openCustomModal web: nama dikosongkan, jumlah = target sekarang.
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf(currentTarget.toString()) }
    var showError by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        TasbihModalBox {
            TasbihModalTitle("Atur Target Kustom")
            TextField(
                value = name,
                onValueChange = { name = it },
                placeholder = {
                    Text(
                        text = "Nama Dzikir",
                        fontFamily = YasinSansFamily,
                        fontSize = 18.sp,
                        color = YasinColors.DarkMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = YasinSansFamily,
                    fontSize = 18.sp,
                    color = YasinColors.DarkText,
                    textAlign = TextAlign.Center
                ),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = YasinColors.DarkBackground,
                    unfocusedContainerColor = YasinColors.DarkBackground,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = YasinColors.AccentOrange
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            TextField(
                value = amount,
                onValueChange = {
                    amount = it.filter { ch -> ch.isDigit() }
                    showError = false
                },
                placeholder = {
                    Text(
                        text = "Jumlah Target",
                        fontFamily = YasinSansFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = YasinColors.DarkMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = TextStyle(
                    fontFamily = YasinSansFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = YasinColors.DarkText,
                    textAlign = TextAlign.Center
                ),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = YasinColors.DarkBackground,
                    unfocusedContainerColor = YasinColors.DarkBackground,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = YasinColors.AccentOrange
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (showError) {
                Text(
                    text = "Jumlah target harus lebih dari 0.",
                    fontFamily = YasinSansFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = YasinColors.Red,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TasbihModalButton(
                    label = "Batal",
                    save = false,
                    modifier = Modifier.weight(1f),
                    onClick = onDismiss
                )
                TasbihModalButton(
                    label = "Simpan",
                    save = true,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        // Web diam saja kalau jumlah tidak valid; di sini
                        // beri pesan dan modal tetap terbuka (dicatat).
                        if (!onSave(name, amount)) showError = true
                    }
                )
            }
        }
    }
}

@Composable
fun TasbihSettingsDialog(
    state: TasbihUiState,
    onToggleSound: () -> Unit,
    onToggleVibrate: () -> Unit,
    onToggleZen: () -> Unit,
    onOpenFullHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        TasbihModalBox {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                TasbihModalTitle("Pengaturan")

                TasbihSettingsSection("Sistem & Efek")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(YasinColors.DarkBackground)
                ) {
                    TasbihSettingSwitchRow(
                        label = "Suara Klik",
                        checked = state.isSoundOn,
                        onToggle = onToggleSound,
                        showDivider = true
                    )
                    TasbihSettingSwitchRow(
                        label = "Getar (Vibrator)",
                        checked = state.isVibrate,
                        onToggle = onToggleVibrate,
                        showDivider = false
                    )
                }

                TasbihSettingsSection("Fokus Ibadah & Data")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(YasinColors.DarkBackground)
                ) {
                    TasbihSettingSwitchRow(
                        label = "Zen Mode",
                        checked = state.isZenMode,
                        onToggle = onToggleZen,
                        showDivider = false
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(YasinColors.AccentOrange)
                        .clickable { onOpenFullHistory() }
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Storage,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Lihat Database History (JSON)",
                        fontFamily = YasinSansFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1
                    )
                }

                TasbihSettingsSection("Developer Info")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(YasinColors.DarkBackground)
                ) {
                    val links = listOf(
                        Triple(
                            "Instagram",
                            "sahal_arbani413",
                            "https://www.instagram.com/sahal_arbani413"
                        ),
                        Triple(
                            "Facebook",
                            "m.mahfudh.71",
                            "https://www.facebook.com/m.mahfudh.71"
                        ),
                        Triple(
                            "TikTok",
                            "sahal.arbani",
                            "https://www.tiktok.com/@sahal.arbani"
                        ),
                        Triple(
                            "YouTube",
                            "sahalarbani",
                            "https://youtube.com/@sahalarbani"
                        )
                    )
                    links.forEachIndexed { index, (label, handle, url) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    try {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                        )
                                    } catch (_: Exception) {
                                        // Tidak ada browser: abaikan, jangan crash.
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                fontFamily = YasinSansFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = YasinColors.AccentOrange
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = handle,
                                    fontFamily = YasinSansFamily,
                                    fontSize = 13.sp,
                                    color = YasinColors.DarkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = YasinColors.DarkMuted
                                )
                            }
                        }
                        if (index != links.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(TasbihDivider)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                TasbihModalButton(
                    label = "Tutup",
                    save = false,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onDismiss
                )
            }
        }
    }
}

@Composable
private fun TasbihSettingsSection(text: String) {
    Text(
        text = text.uppercase(),
        fontFamily = YasinSansFamily,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        color = TasbihTextSec,
        modifier = Modifier.padding(start = 5.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun TasbihSettingSwitchRow(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
    showDivider: Boolean
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontFamily = YasinSansFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = YasinColors.DarkText
            )
            // .ios-switch web: aktif hijau #34C759, mati #39393D (night).
            Switch(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = YasinColors.Green,
                    checkedBorderColor = Color.Transparent,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = Color(0xFF39393D),
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(TasbihDivider)
            )
        }
    }
}

@Composable
fun TasbihFullHistoryDialog(
    fullHistory: List<TasbihHistoryEntry>,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        TasbihModalBox(modifier = Modifier.fillMaxHeight(0.8f)) {
            Column(modifier = Modifier.fillMaxHeight()) {
                TasbihModalTitle("Database JSON Riwayat")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(YasinColors.DarkBackground)
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp)
                ) {
                    if (fullHistory.isEmpty()) {
                        Text(
                            text = "Database riwayat kosong.",
                            fontFamily = YasinSansFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = TasbihTextSec,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    } else {
                        fullHistory.forEachIndexed { index, entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${index + 1}. ${entry.amount}x (${entry.mode})",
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
                            if (index != fullHistory.lastIndex) {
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
                Spacer(modifier = Modifier.height(15.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TasbihModalButton(
                        label = "Hapus Semua",
                        save = false,
                        modifier = Modifier.weight(1f),
                        onClick = onClearAll
                    )
                    TasbihModalButton(
                        label = "Tutup",
                        save = true,
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss
                    )
                }
            }
        }
    }
}
