package com.alquran.pro.ui.update

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.alquran.pro.ui.theme.YasinColors
import com.alquran.pro.ui.theme.YasinSansFamily

/**
 * Panel "Log Pembaruan" 1:1 dari update-modal.html + showUpdateModal()
 * (index.html) — overlay gelap, kartu max-width 360 radius 24,
 * judul, badge versi, tanggal, tombol Update Sekarang (aksen oranye
 * SOLID #FF9F0A — di web --ios-blue memang oranye), daftar
 * Peningkatan Fitur (hijau) / Petunjuk Penggunaan (kuning) /
 * Perbaikan Sistem (merah), tombol Tutup di bawah.
 * Dialog, bukan halaman — aturan jarak atas hero tidak berlaku di sini.
 */
@Composable
fun UpdateDialog(
    info: UpdateInfo,
    upToDate: Boolean,
    downloading: Boolean,
    progress: Float?,
    downloaded: Boolean,
    downloadFailed: Boolean,
    onUpdateClick: () -> Unit,
    onInstallClick: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(YasinColors.DarkCard)
                    .padding(top = 24.dp, start = 20.dp, end = 20.dp, bottom = 10.dp)
            ) {
                Text(
                    text = "Log Pembaruan",
                    fontFamily = YasinSansFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = YasinColors.DarkText,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )

                Column(
                    modifier = Modifier
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(top = 10.dp, bottom = 24.dp)
                ) {
                    // Badge + tanggal, rata tengah (web: text-align center).
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (upToDate) {
                                "Versi Saat Ini: ${info.version}"
                            } else {
                                "Versi Baru: ${info.version}"
                            },
                            fontFamily = YasinSansFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = YasinColors.DarkText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (upToDate) YasinColors.Green else YasinColors.AccentOrange
                                )
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "Diperbarui: ${info.tanggal_update}",
                        fontFamily = YasinSansFamily,
                        fontSize = 13.sp,
                        color = YasinColors.DarkMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    if (upToDate) {
                        Button(
                            onClick = {},
                            enabled = false,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                disabledContainerColor = YasinColors.DarkGrayFill,
                                disabledContentColor = YasinColors.DarkMuted
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = "Aplikasi Sudah Terkini",
                                fontFamily = YasinSansFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (downloaded) {
                        Button(
                            onClick = onInstallClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = YasinColors.AccentOrange,
                                contentColor = YasinColors.DarkText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = "Pasang Sekarang",
                                fontFamily = YasinSansFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Button(
                            onClick = onUpdateClick,
                            enabled = !downloading,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = YasinColors.AccentOrange,
                                contentColor = YasinColors.DarkText
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = if (downloading) {
                                    val percent = progress?.let { (it * 100).toInt() }
                                    if (percent != null) "Mengunduh... $percent%" else "Mengunduh..."
                                } else if (downloadFailed) {
                                    "Coba Unduh Lagi"
                                } else {
                                    "Update Sekarang"
                                },
                                fontFamily = YasinSansFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (downloading) {
                            Spacer(modifier = Modifier.height(12.dp))
                            if (progress != null) {
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = YasinColors.AccentOrange,
                                    trackColor = YasinColors.DarkGrayFill,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                LinearProgressIndicator(
                                    color = YasinColors.AccentOrange,
                                    trackColor = YasinColors.DarkGrayFill,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    UpdateSection(
                        title = "Peningkatan Fitur",
                        titleColor = YasinColors.Green,
                        items = info.fitur_baru
                    )
                    UpdateSection(
                        title = "Petunjuk Penggunaan",
                        titleColor = YasinColors.Warning,
                        items = info.petunjuk
                    )
                    UpdateSection(
                        title = "Perbaikan Sistem",
                        titleColor = YasinColors.Red,
                        items = info.bug
                    )
                }

                // Tombol Tutup di bawah, dipisah divider 0.5dp (web: border-top).
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(YasinColors.DarkGlassBorder)
                )
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text = "Tutup",
                        fontFamily = YasinSansFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = YasinColors.AccentOrange
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdateSection(
    title: String,
    titleColor: androidx.compose.ui.graphics.Color,
    items: List<String>
) {
    if (items.isEmpty()) return
    Text(
        text = title,
        fontFamily = YasinSansFamily,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        color = titleColor,
        modifier = Modifier.padding(bottom = 10.dp)
    )
    for (item in items) {
        Text(
            text = "•  $item",
            fontFamily = YasinSansFamily,
            fontSize = 14.sp,
            color = YasinColors.DarkText,
            modifier = Modifier.padding(bottom = 6.dp)
        )
    }
    Spacer(modifier = Modifier.height(14.dp))
}

/**
 * Popup penjelasan SEBELUM download: izin "install dari sumber tidak
 * dikenal" (REQUEST_INSTALL_PACKAGES) belum diberikan. User mengetuk
 * "Buka Pengaturan" -> Settings ACTION_MANAGE_UNKNOWN_APP_SOURCES,
 * kembali -> izin dicek ulang, baru lanjut download. Download TIDAK
 * pernah dimulai sebelum izin ini ada.
 */
@Composable
fun UpdatePermissionDialog(
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(YasinColors.DarkCard)
                    .padding(20.dp)
            ) {
                Text(
                    text = "Izin Instal Aplikasi",
                    fontFamily = YasinSansFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = YasinColors.DarkText
                )
                Text(
                    text = "Untuk memasang pembaruan, izinkan aplikasi ini " +
                        "menginstal aplikasi dari sumber tidak dikenal. " +
                        "Izin hanya dipakai untuk memasang pembaruan Al-Qur'an Pro.",
                    fontFamily = YasinSansFamily,
                    fontSize = 14.sp,
                    color = YasinColors.DarkMuted,
                    modifier = Modifier.padding(top = 12.dp, bottom = 20.dp)
                )
                Button(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = YasinColors.AccentOrange,
                        contentColor = YasinColors.DarkText
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = "Buka Pengaturan",
                        fontFamily = YasinSansFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = "Nanti",
                        fontFamily = YasinSansFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = YasinColors.AccentOrange
                    )
                }
            }
        }
    }
}
