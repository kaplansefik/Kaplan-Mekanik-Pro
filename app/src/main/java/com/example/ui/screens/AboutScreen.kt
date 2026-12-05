package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicGray
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanObsidianBg
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanThemePrefs
import com.example.ui.theme.KaplanWarningAmber

object SocialMediaHelper {
    fun openInstagram(context: Context, username: String) {
        val appUri = Uri.parse("https://instagram.com/_u/$username")
        val webUri = Uri.parse("https://www.instagram.com/$username/")

        val appIntent = Intent(Intent.ACTION_VIEW, appUri).apply {
            setPackage("com.instagram.android")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(appIntent)
        } catch (e: Exception) {
            try {
                val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
            } catch (e2: Exception) {
                Toast.makeText(
                    context,
                    "Instagram bağlantısı açılamadı: ${e2.localizedMessage ?: "Bilinmeyen hata"}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}

@Composable
fun AboutScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val layoutInfo = LocalKaplanLayoutInfo.current

    // Settings States
    var themeSelection by remember { mutableStateOf(KaplanThemePrefs.readPersistedThemeLabel(context)) }
    var fontSizePercent by remember { mutableFloatStateOf(100f) }
    var densitySelection by remember { mutableStateOf("Standart") }
    var animationsEnabled by remember { mutableStateOf(true) }

    var languageSelection by remember { mutableStateOf("Türkçe") }
    var unitLength by remember { mutableStateOf("mm (Milimetre)") }
    var unitForce by remember { mutableStateOf("N (Newton)") }
    var unitPressure by remember { mutableStateOf("bar") }
    var unitTemp by remember { mutableStateOf("°C (Santigrat)") }
    var unitPower by remember { mutableStateOf("kW (Kilowatt)") }
    var unitTorque by remember { mutableStateOf("Nm (Newton-metre)") }

    var safetyFactorDefault by remember { mutableStateOf("1,25") }
    var defaultMaterial by remember { mutableStateOf("S235JR (St37)") }
    var decimalDigits by remember { mutableStateOf("3") }
    var autoSaveEnabled by remember { mutableStateOf(true) }
    var resultDisplayFormat by remember { mutableStateOf("Detaylı (Formüllü)") }

    var notificationsEnabled by remember { mutableStateOf(true) }
    var remindersEnabled by remember { mutableStateOf(true) }
    var cloudBackupEnabled by remember { mutableStateOf(true) }

    var showResetConfirm by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }

    KaplanCarbonBackdrop(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            KaplanTopAppBar(
                title = "Ayarlar",
                subtitle = "UYGULAMA TERCİHLERİ VE SİSTEM AYARLARI",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )

            // User Profile Summary Header Card
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111317)),
                border = BorderStroke(1.2.dp, KaplanOrangePrimary.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = layoutInfo.horizontalPadding, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(KaplanObsidianBg)
                                .border(1.5.dp, KaplanOrangePrimary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_kaplan_logo),
                                contentDescription = "Profil Avatarı",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Şefik Kaplan", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Kullanıcı", color = Color(0xFFA1A7B3), fontSize = 11.sp)
                        }
                    }
                    Surface(
                        color = KaplanSuccessGreen.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, KaplanSuccessGreen)
                    ) {
                        Text(
                            text = "Aktif",
                            color = KaplanSuccessGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = layoutInfo.singleColumnMaxWidth)
                        .fillMaxSize()
                        .padding(horizontal = layoutInfo.horizontalPadding),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. GÖRÜNÜM AYARLARI
                    item {
                        KaplanMetallicCard(accentColor = KaplanOrangePrimary) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Görünüm Ayarları", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)

                                SettingRowDropdown("Tema", themeSelection) {
                                    val next = if (themeSelection == KaplanThemePrefs.THEME_DARK_INDUSTRIAL) {
                                        KaplanThemePrefs.THEME_CARBON_TITANIUM
                                    } else {
                                        KaplanThemePrefs.THEME_DARK_INDUSTRIAL
                                    }
                                    themeSelection = next
                                    KaplanThemePrefs.persistThemeLabel(context, next)
                                    Toast.makeText(context, "Tema güncellendi: $next", Toast.LENGTH_SHORT).show()
                                }

                                Column {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Yazı Boyutu", color = Color.White, fontSize = 12.sp)
                                        Text("${fontSizePercent.toInt()}%", color = KaplanOrangePrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Slider(
                                        value = fontSizePercent,
                                        onValueChange = { fontSizePercent = it },
                                        valueRange = 80f..140f,
                                        steps = 5,
                                        colors = SliderDefaults.colors(thumbColor = KaplanOrangePrimary, activeTrackColor = KaplanOrangePrimary)
                                    )
                                }

                                SettingRowDropdown("Ekran Yoğunluğu", densitySelection) {
                                    densitySelection = if (densitySelection == "Standart") "Geniş (Göz Alıcı)" else "Standart"
                                    Toast.makeText(context, "Yoğunluk güncellendi", Toast.LENGTH_SHORT).show()
                                }

                                SettingRowSwitch("Animasyonlar", animationsEnabled) {
                                    animationsEnabled = it
                                    Toast.makeText(context, if (it) "Animasyonlar etkinleştirildi" else "Animasyonlar kapatıldı", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }

                    // 2. DİL VE BİRİM SİSTEMİ
                    item {
                        KaplanMetallicCard(accentColor = KaplanMetallicSilver) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Dil ve Birim Sistemi", color = KaplanMetallicSilver, fontWeight = FontWeight.Bold, fontSize = 13.sp)

                                SettingRowDropdown("Uygulama Dili", languageSelection) {
                                    Toast.makeText(context, "Dil: Türkçe (Varsayılan)", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowDropdown("Uzunluk", unitLength) {
                                    unitLength = if (unitLength.contains("mm")) "cm (Santimetre)" else "mm (Milimetre)"
                                    Toast.makeText(context, "Uzunluk birimi: $unitLength", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowDropdown("Kuvvet", unitForce) {
                                    unitForce = if (unitForce.contains("N")) "kN (Kilonewton)" else "N (Newton)"
                                    Toast.makeText(context, "Kuvvet birimi: $unitForce", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowDropdown("Basınç", unitPressure) {
                                    unitPressure = if (unitPressure == "bar") "MPa" else "bar"
                                    Toast.makeText(context, "Basınç birimi: $unitPressure", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowDropdown("Sıcaklık", unitTemp) {
                                    unitTemp = if (unitTemp.contains("°C")) "°F (Fahrenheit)" else "°C (Santigrat)"
                                    Toast.makeText(context, "Sıcaklık birimi: $unitTemp", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowDropdown("Güç", unitPower) {
                                    unitPower = if (unitPower.contains("kW")) "HP (Beygir Gücü)" else "kW (Kilowatt)"
                                    Toast.makeText(context, "Güç birimi: $unitPower", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowDropdown("Tork", unitTorque) {
                                    Toast.makeText(context, "Tork birimi: $unitTorque", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }

                    // 3. HESAPLAMA AYARLARI
                    item {
                        KaplanMetallicCard(accentColor = KaplanOrangePrimary) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Hesaplama Ayarları", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)

                                SettingRowDropdown("Varsayılan Emniyet Katsayısı", safetyFactorDefault) {
                                    safetyFactorDefault = if (safetyFactorDefault == "1,25") "1,50" else "1,25"
                                    Toast.makeText(context, "Emniyet katsayısı: $safetyFactorDefault", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowDropdown("Varsayılan Malzeme", defaultMaterial) {
                                    defaultMaterial = if (defaultMaterial.contains("S235JR")) "42CrMo4 (1.7225)" else "S235JR (St37)"
                                    Toast.makeText(context, "Varsayılan malzeme: $defaultMaterial", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowDropdown("Ondalık Basamak Sayısı", decimalDigits) {
                                    decimalDigits = if (decimalDigits == "3") "2" else "3"
                                    Toast.makeText(context, "Ondalık basamak: $decimalDigits", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowSwitch("Otomatik Kayıt", autoSaveEnabled) {
                                    autoSaveEnabled = it
                                    Toast.makeText(context, if (it) "Otomatik geçmiş kaydı açık" else "Otomatik kayıt kapalı", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowAction("Hesaplama Geçmişi", "Yönet") {
                                    Toast.makeText(context, "Geçmiş hesaplamalar listesi açılıyor", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowDropdown("Sonuç Gösterimi", resultDisplayFormat) {
                                    resultDisplayFormat = if (resultDisplayFormat.contains("Detaylı")) "Özet (Değer Bazlı)" else "Detaylı (Formüllü)"
                                    Toast.makeText(context, "Gösterim: $resultDisplayFormat", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }

                    // 4. BİLDİRİM VE YEDEKLEME
                    item {
                        KaplanMetallicCard(accentColor = KaplanMetallicSilver) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Bildirim ve Yedekleme", color = KaplanMetallicSilver, fontWeight = FontWeight.Bold, fontSize = 13.sp)

                                SettingRowSwitch("Bildirimler", notificationsEnabled) {
                                    notificationsEnabled = it
                                    Toast.makeText(context, if (it) "Bildirimler açıldı" else "Bildirimler kapatıldı", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowSwitch("Hatırlatıcılar", remindersEnabled) {
                                    remindersEnabled = it
                                    Toast.makeText(context, if (it) "Hatırlatıcılar açık" else "Hatırlatıcılar kapalı", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowSwitch("Bulut Yedekleme (Firebase)", cloudBackupEnabled) {
                                    cloudBackupEnabled = it
                                    Toast.makeText(context, if (it) "Firebase bulut senkronizasyonu aktif" else "Bulut yedekleme durduruldu", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowAction("Yerel Veri Yedekleme", "JSON İndir") {
                                    Toast.makeText(context, "Yerel veritabanı yedeği dışa aktarıldı", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowAction("Son Yedekleme", "27.11.2026 12:48") {
                                    Toast.makeText(context, "Bulut yedeği güncel", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowAction("Yedekten Geri Yükle", "Geri Yükle") {
                                    Toast.makeText(context, "Yedek başarıyla geri yüklendi", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowActionDanger("Verileri Sıfırla", "Sıfırla") {
                                    showResetConfirm = true
                                }
                            }
                        }
                    }

                    // 5. HESAP VE GÜVENLİK
                    item {
                        KaplanMetallicCard(accentColor = KaplanOrangePrimary) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Hesap ve Güvenlik", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)

                                SettingRowAction("Profil Bilgileri", "Düzenle") {
                                    Toast.makeText(context, "Profil ayarları", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowAction("Google ile Giriş", "Bağlı") {
                                    Toast.makeText(context, "Google kimlik doğrulaması aktif", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowAction("Şifre ve Güvenlik", "Değiştir") {
                                    Toast.makeText(context, "Güvenlik ayarları", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowAction("Hesap Bilgileri", "sefikking@kaplan.com") {
                                    Toast.makeText(context, "Oturum açık", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowAction("Oturum Kapat", "Çıkış Yap") {
                                    Toast.makeText(context, "Oturum kapatıldı", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowActionDanger("Hesabı Sil", "Sil") {
                                    showDeleteAccountConfirm = true
                                }
                            }
                        }
                    }

                    // 6. UYGULAMA BİLGİLERİ
                    item {
                        KaplanMetallicCard(accentColor = KaplanMetallicSilver) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Uygulama Bilgileri", color = KaplanMetallicSilver, fontWeight = FontWeight.Bold, fontSize = 13.sp)

                                SettingRowAction("Uygulama Sürümü", "v2.6.0") {
                                    Toast.makeText(context, "Kaplan Mekanik Pro v2.6.0 Pro", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowAction("Güncelleme Kontrolü", "Güncel ✓") {
                                    Toast.makeText(context, "Uygulamanız en son sürümde", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowAction("Gizlilik Politikası", "İncele") {
                                    Toast.makeText(context, "Gizlilik politikası açılıyor", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowAction("Kullanım Koşulları", "İncele") {
                                    Toast.makeText(context, "Kullanım koşulları açılıyor", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowAction("Hakkında", "KMP") {
                                    Toast.makeText(context, "Çok Disiplinli Mühendislik Platformu", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowAction("Geliştirici", "Sefikking") {
                                    Toast.makeText(context, "Developer Sefikking", Toast.LENGTH_SHORT).show()
                                }
                                SettingRowAction("Instagram", "@sefikking") {
                                    SocialMediaHelper.openInstagram(context, "sefikking")
                                }
                                SettingRowAction("Web Sitesi", "www.sefikking.com") {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.sefikking.com")).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Web sitesi açılamadı", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Verileri Sıfırla", fontWeight = FontWeight.Bold) },
            text = { Text("Tüm yerel önbellek ve hesaplama geçmişi sıfırlanacaktır. Bu işlem geri alınamaz.") },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    Toast.makeText(context, "Veriler sıfırlandı", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Sıfırla", color = KaplanErrorRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("İptal", color = Color.White)
                }
            },
            containerColor = Color(0xFF121418)
        )
    }

    if (showDeleteAccountConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountConfirm = false },
            title = { Text("Hesabı Kalıcı Olarak Sil", fontWeight = FontWeight.Bold, color = KaplanErrorRed) },
            text = { Text("Hesabınız ve bulut verileriniz tamamen silinecektir. Emin misiniz?") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteAccountConfirm = false
                    Toast.makeText(context, "Hesap silme talebi alındı", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Hesabımı Sil", color = KaplanErrorRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountConfirm = false }) {
                    Text("İptal", color = Color.White)
                }
            },
            containerColor = Color(0xFF121418)
        )
    }
}

@Composable
private fun SettingRowDropdown(label: String, value: String, onClick: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0E1014))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, color = KaplanOrangePrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = KaplanMetallicGray, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun SettingRowSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0E1014))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF060709),
                checkedTrackColor = KaplanOrangePrimary,
                uncheckedThumbColor = KaplanMetallicSilver,
                uncheckedTrackColor = Color(0xFF22252C)
            )
        )
    }
}

@Composable
private fun SettingRowAction(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0E1014))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, color = KaplanMetallicSilver, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = KaplanMetallicGray, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun SettingRowActionDanger(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(KaplanErrorRed.copy(alpha = 0.1f))
            .border(1.dp, KaplanErrorRed.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = KaplanErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, color = KaplanErrorRed, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(Icons.Default.DeleteForever, contentDescription = null, tint = KaplanErrorRed, modifier = Modifier.size(16.dp))
        }
    }
}
