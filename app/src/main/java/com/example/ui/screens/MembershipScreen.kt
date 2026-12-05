package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.membership.ProfilePreferencesStore
import com.example.data.membership.onGoogleSignInClicked
import com.example.data.membership.signOutUser
import com.example.ui.components.KaplanCarbonBackdrop
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.KaplanTopAppBar
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanObsidianBg
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MembershipScreen(
    uiState: MembershipUiState,
    onNavigateBack: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onUpdateProfile: (String, String, String) -> Unit,
    onRequestDeletion: (String) -> Unit,
    onCancelDeletion: () -> Unit,
    onAuthFeedback: (status: String?, error: String?) -> Unit,
    onSignInSuccess: () -> Unit = {},
    onSelectNavTab: (Int) -> Unit = {},
    showEmbeddedBottomBar: Boolean = false,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val profilePrefs = remember(context) { ProfilePreferencesStore(context) }
    val layoutInfo = LocalKaplanLayoutInfo.current
    val lazyListState = rememberLazyListState()

    // Active Tab State (0: Profil Düzenle, 1: Hesap Bilgileri, 2: Güvenlik, 3: Bağlantılar, 4: Oturum Yönetimi)
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    // Dialog States
    var isGoogleSignInLoading by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showChangePhotoDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showSignOutConfirmDialog by remember { mutableStateOf(false) }
    var showDeleteRequestDialog by remember { mutableStateOf(false) }
    var showExportDataDialog by remember { mutableStateOf(false) }
    var showSessionDetailDialog by remember { mutableStateOf<String?>(null) }

    // Device Hardware Sensors Check (Rule: Desteklenmeyen özellikleri aktifmiş gibi gösterme)
    val hasFingerprintSensor = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
    }
    val hasFaceUnlockSensor = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_FACE)
        } else false
    }

    // Security & Local Extra Profile State (Persisted per-UID in ProfilePreferencesStore)
    val initialExtras = remember(uiState.currentUid, hasFingerprintSensor) {
        profilePrefs.load(uiState.currentUid, hasFingerprintSensor)
    }
    var is2FaEnabled by remember(uiState.currentUid) { mutableStateOf(initialExtras.twoFaEnabled) }
    var isBiometricEnabled by remember(uiState.currentUid) { mutableStateOf(initialExtras.biometricEnabled && hasFingerprintSensor) }
    var isFaceUnlockEnabled by remember(uiState.currentUid) { mutableStateOf(initialExtras.faceUnlockEnabled && hasFaceUnlockSensor) }

    // Profile Edit Inputs
    var editName by remember { mutableStateOf("") }
    var editUsername by remember(uiState.currentUid) { mutableStateOf(initialExtras.username) }
    var editPhone by remember(uiState.currentUid) { mutableStateOf(initialExtras.phone) }
    var editProfession by remember { mutableStateOf("") }
    var editCompany by remember { mutableStateOf("") }
    var deletionReasonInput by remember { mutableStateOf("") }

    // Avatar & Photo Picker state
    var selectedPhotoPath by remember(uiState.currentUid) { mutableStateOf(initialExtras.photoUri) }
    var selectedAvatarIndex by remember(uiState.currentUid) { mutableIntStateOf(initialExtras.avatarIndex) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = copyProfilePhotoToAppFiles(context, uiState.currentUid, uri)
            if (savedPath != null) {
                selectedPhotoPath = savedPath
                profilePrefs.savePhoto(uiState.currentUid, savedPath, selectedAvatarIndex)
                Toast.makeText(context, "Profil fotoğrafı güncellendi", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Seçilen fotoğraf okunamadı", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val loadedAvatarBitmap: ImageBitmap? = remember(selectedPhotoPath) {
        if (selectedPhotoPath.isNotBlank()) {
            runCatching {
                val file = File(selectedPhotoPath)
                if (file.exists()) {
                    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                } else null
            }.getOrNull()
        } else null
    }

    // Sync from real Firebase/Firestore profile + persisted per-UID preferences
    LaunchedEffect(uiState.currentUid, uiState.isSignedIn, uiState.profile, uiState.authDisplayName, uiState.authEmail) {
        val extras = profilePrefs.load(uiState.currentUid, hasFingerprintSensor)
        is2FaEnabled = extras.twoFaEnabled
        isBiometricEnabled = extras.biometricEnabled && hasFingerprintSensor
        isFaceUnlockEnabled = extras.faceUnlockEnabled && hasFaceUnlockSensor
        selectedPhotoPath = extras.photoUri
        selectedAvatarIndex = extras.avatarIndex

        if (!uiState.isSignedIn) {
            editName = ""
            editUsername = extras.username
            editPhone = extras.phone
            editProfession = ""
            editCompany = ""
        } else {
            val p = uiState.profile
            val resolvedName = p?.displayName?.ifBlank { uiState.authDisplayName }
                ?: uiState.authDisplayName
            editName = resolvedName
            editProfession = p?.profession.orEmpty()
            editCompany = p?.company.orEmpty()
            val emailHandle = (p?.email?.ifBlank { uiState.authEmail } ?: uiState.authEmail)
                .substringBefore("@")
            editUsername = extras.username.ifBlank { emailHandle }
            editPhone = extras.phone
        }
    }

    val currentDisplayName = if (uiState.isSignedIn) {
        editName.ifBlank {
            uiState.profile?.displayName?.ifBlank { uiState.authDisplayName }
                ?: uiState.authDisplayName.ifBlank { "KAPLAN Üyesi" }
        }
    } else {
        "Misafir Kullanıcı"
    }

    val currentHandleDisplay = if (uiState.isSignedIn) {
        val handle = editUsername.ifBlank {
            uiState.authEmail.substringBefore("@").ifBlank { "kullanici" }
        }
        "@$handle"
    } else {
        "@misafir"
    }

    val currentEmail = if (uiState.isSignedIn) {
        uiState.profile?.email?.ifBlank { uiState.authEmail }
            ?: uiState.authEmail.ifBlank { "E-posta tanımlı değil" }
    } else {
        "Oturum açılmadı"
    }

    val firebaseMeta = remember(uiState.currentUid, uiState.isSignedIn) {
        if (!uiState.isSignedIn) null else runCatching { Firebase.auth.currentUser?.metadata }.getOrNull()
    }
    val firebaseProviderLabel = remember(uiState.currentUid, uiState.isSignedIn) {
        if (!uiState.isSignedIn) "Bağlı Değil"
        else runCatching {
            val providers = Firebase.auth.currentUser?.providerData?.map { it.providerId }.orEmpty()
            if (providers.any { it.contains("google") }) "Google OAuth 2.0" else "Firebase Kimlik Doğrulama"
        }.getOrDefault("Google OAuth 2.0")
    }

    val membershipDateStr = remember(uiState.isSignedIn, uiState.profile?.createdAt, firebaseMeta) {
        if (!uiState.isSignedIn) {
            "Oturum açılmadı"
        } else {
            val ts = uiState.profile?.createdAt?.toDate()?.time ?: firebaseMeta?.creationTimestamp
            if (ts != null && ts > 0L) {
                SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(ts))
            } else {
                "Aktif Üyelik"
            }
        }
    }

    val lastSignInStr = remember(uiState.isSignedIn, uiState.profile?.lastLoginAt, firebaseMeta) {
        if (!uiState.isSignedIn) {
            "Oturum açılmadı"
        } else {
            val ts = uiState.profile?.lastLoginAt?.toDate()?.time ?: firebaseMeta?.lastSignInTimestamp
            if (ts != null && ts > 0L) {
                SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(ts))
            } else {
                "Mevcut oturum"
            }
        }
    }

    // Real User ID derivation
    val userIdFormatted = remember(uiState.isSignedIn, uiState.currentUid) {
        if (uiState.isSignedIn && !uiState.currentUid.isNullOrBlank()) {
            "KM-" + uiState.currentUid.filter { it.isLetterOrDigit() }.take(7).uppercase()
        } else {
            "Oturum açılmadı"
        }
    }

    // Actual Device Info
    val deviceManufacturer = remember { Build.MANUFACTURER.replaceFirstChar { it.uppercase() } }
    val deviceModel = remember { Build.MODEL }
    val currentDeviceTitle = remember(deviceManufacturer, deviceModel) {
        if (deviceModel.contains(deviceManufacturer, ignoreCase = true)) {
            "Bu Cihaz ($deviceModel)"
        } else {
            "Bu Cihaz ($deviceManufacturer $deviceModel)"
        }
    }

    val startGoogleSignIn: () -> Unit = {
        isGoogleSignInLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isGoogleSignInLoading = false
                onAuthFeedback("Google ile giriş başarılı.", null)
                onSignInSuccess()
            },
            onAuthError = { err ->
                isGoogleSignInLoading = false
                onAuthFeedback(null, err)
            },
            scope = coroutineScope,
            onAuthCancelled = { isGoogleSignInLoading = false }
        )
    }

    KaplanCarbonBackdrop(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Top App Bar with back button and logo
            KaplanTopAppBar(
                title = "Profil ve Kullanıcı Hesabı",
                subtitle = "Kullanıcı bilgileri, hesap yönetimi ve güvenlik ayarları",
                canNavigateBack = true,
                onNavigateBack = onNavigateBack
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier
                        .widthIn(max = layoutInfo.singleColumnMaxWidth)
                        .fillMaxSize()
                        .padding(horizontal = layoutInfo.horizontalPadding)
                        .testTag("membership_lazy_column"),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Compact Free Access Status Banner (also preserves testTag for compliance)
                    item(key = "free_access_banner") {
                        KaplanMetallicCard(
                            accentColor = KaplanSuccessGreen,
                            cornerRadius = 12.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("membership_free_access_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = null,
                                        tint = KaplanSuccessGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "ÜCRETSİZ TAM ERİŞİM AKTİF",
                                        color = KaplanSuccessGreen,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.5.sp
                                    )
                                }
                                Text(
                                    text = "Tüm Modüller Açık",
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Feedback Banners
                    if (!uiState.statusMessage.isNullOrBlank() || !uiState.errorMessage.isNullOrBlank()) {
                        item(key = "auth_feedback_banner") {
                            val isErr = !uiState.errorMessage.isNullOrBlank()
                            Surface(
                                color = if (isErr) Color(0xFF2B0E12) else Color(0xFF0E291A),
                                border = BorderStroke(1.dp, if (isErr) KaplanErrorRed else KaplanSuccessGreen),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = uiState.errorMessage ?: uiState.statusMessage.orEmpty(),
                                    color = if (isErr) Color(0xFFFCA5A5) else KaplanSuccessGreen,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    // =========================================================================
                    // 1. HERO USER PROFILE CARD (Avatar + Google Sign-In or Real User Info)
                    // =========================================================================
                    item(key = "hero_profile_card") {
                        KaplanMetallicCard(
                            accentColor = KaplanOrangePrimary,
                            cornerRadius = 14.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("membership_profile_card")
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                // Background Blueprint Art overlay on the right
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .size(160.dp, 120.dp)
                                        .padding(end = 6.dp)
                                ) {
                                    ProfileHeroBlueprintGearsArt(modifier = Modifier.fillMaxSize())
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                            // Circular Avatar with golden glow ring and Camera icon
                                            Box(
                                                modifier = Modifier.size(74.dp),
                                                contentAlignment = Alignment.BottomEnd
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(72.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            Brush.radialGradient(
                                                                colors = listOf(
                                                                    Color(0xFFFFB300),
                                                                    Color(0xFFE65100),
                                                                    KaplanObsidianBg
                                                                )
                                                            )
                                                        )
                                                        .border(2.dp, KaplanOrangePrimary, CircleShape)
                                                        .clickable { showChangePhotoDialog = true },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (loadedAvatarBitmap != null) {
                                                        Image(
                                                            bitmap = loadedAvatarBitmap,
                                                            contentDescription = "Profil Fotoğrafı",
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .size(66.dp)
                                                                .clip(CircleShape)
                                                        )
                                                    } else {
                                                        val fallbackRes = when (selectedAvatarIndex) {
                                                            1 -> R.drawable.img_cat_ai
                                                            2 -> R.drawable.ic_kaplan_emblem
                                                            else -> R.drawable.ic_kaplan_logo
                                                        }
                                                        Image(
                                                            painter = painterResource(id = fallbackRes),
                                                            contentDescription = "Profil Avatarı",
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .size(60.dp)
                                                                .clip(CircleShape)
                                                        )
                                                    }
                                                }

                                                // Orange Camera badge icon
                                                Box(
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .clip(CircleShape)
                                                        .background(KaplanOrangePrimary)
                                                        .border(1.2.dp, Color.White, CircleShape)
                                                        .clickable { showChangePhotoDialog = true }
                                                        .testTag("btn_change_profile_photo"),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.CameraAlt,
                                                        contentDescription = "Fotoğrafı Değiştir",
                                                        tint = Color(0xFF080B10),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.width(12.dp))

                                            // Profile Information text
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                val statusColor = when {
                                                    !uiState.isSignedIn -> KaplanWarningAmber
                                                    uiState.isSuspended -> KaplanErrorRed
                                                    uiState.profile?.deletionRequested == true -> KaplanWarningAmber
                                                    else -> KaplanSuccessGreen
                                                }
                                                val statusText = when {
                                                    !uiState.isSignedIn -> "Misafir Modu"
                                                    uiState.isSuspended -> "Askıda"
                                                    uiState.profile?.deletionRequested == true -> "Silme Talebi"
                                                    else -> "Aktif Hesap"
                                                }

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    ) {
                                                        Text(
                                                            text = currentDisplayName,
                                                            color = Color.White,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 16.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (uiState.isSignedIn && uiState.isEmailVerified) {
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Icon(
                                                                imageVector = Icons.Default.Verified,
                                                                contentDescription = "Doğrulanmış Hesap",
                                                                tint = KaplanSuccessGreen,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }

                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = statusColor.copy(alpha = 0.18f),
                                                        border = BorderStroke(1.dp, statusColor)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Icon(
                                                                imageVector = if (uiState.isSignedIn && !uiState.isSuspended) Icons.Default.Check else Icons.Default.Info,
                                                                contentDescription = null,
                                                                tint = statusColor,
                                                                modifier = Modifier.size(12.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Text(
                                                                text = statusText,
                                                                color = statusColor,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 10.sp
                                                            )
                                                        }
                                                    }
                                                }

                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.Person,
                                                        contentDescription = null,
                                                        tint = Color(0xFF9CA3AF),
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = currentHandleDisplay,
                                                        color = Color(0xFFD4D8DF),
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }

                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.Email,
                                                        contentDescription = null,
                                                        tint = Color(0xFF9CA3AF),
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = currentEmail,
                                                        color = Color(0xFFD4D8DF),
                                                        fontSize = 10.5.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.Badge,
                                                        contentDescription = null,
                                                        tint = KaplanOrangePrimary,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "Oluşturma: $membershipDateStr",
                                                        color = KaplanOrangePrimary,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }

                                        // Hero Quick Auth / Profile Actions (Always composed inside Hero card)
                                        if (!uiState.isSignedIn) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Button(
                                                onClick = startGoogleSignIn,
                                                enabled = !isGoogleSignInLoading,
                                                colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 46.dp)
                                                    .testTag("btn_google_sign_in")
                                            ) {
                                                if (isGoogleSignInLoading) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(16.dp),
                                                        strokeWidth = 2.dp,
                                                        color = Color(0xFF080B10)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                }
                                                Text(
                                                    text = "Google ile Giriş Yap / Hesap Bağla",
                                                    color = Color(0xFF080B10),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 12.5.sp
                                                )
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = { showEditProfileDialog = true },
                                                    colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary),
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .defaultMinSize(minHeight = 44.dp)
                                                        .testTag("btn_edit_profile")
                                                ) {
                                                    Icon(Icons.Default.Edit, contentDescription = null, tint = Color(0xFF080B10), modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Text("Profili Düzenle", color = Color(0xFF080B10), fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                                }

                                                OutlinedButton(
                                                    onClick = { showSignOutConfirmDialog = true },
                                                    border = BorderStroke(1.dp, KaplanOrangePrimary.copy(alpha = 0.7f)),
                                                    shape = RoundedCornerShape(8.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .defaultMinSize(minHeight = 44.dp)
                                                        .testTag("btn_sign_out")
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Text("Oturumu Kapat", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                    // =========================================================================
                    // 2. 5 TABS (NAVIGATION PILLS -> Scroll/Open Real Sections)
                    // =========================================================================
                    item(key = "profile_section_tabs") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val tabs = listOf(
                                Triple(0, "Profil Düzenle", Icons.Default.Edit),
                                Triple(1, "Hesap Bilgileri", Icons.Default.Badge),
                                Triple(2, "Güvenlik", Icons.Default.Security),
                                Triple(3, "Bağlantılar", Icons.Default.Link),
                                Triple(4, "Oturum Yönetimi", Icons.Default.Devices)
                            )
                            items(tabs) { (idx, title, icon) ->
                                val isSelected = selectedTab == idx
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) KaplanOrangePrimary else Color(0xFF111317),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.4.dp else 1.dp,
                                        color = if (isSelected) Color(0xFFFFD54F) else Color(0xFF2D3139)
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            selectedTab = idx
                                            when (idx) {
                                                0 -> showEditProfileDialog = true
                                                1 -> coroutineScope.launch { lazyListState.animateScrollToItem(3) }
                                                2 -> coroutineScope.launch { lazyListState.animateScrollToItem(4) }
                                                3 -> coroutineScope.launch { lazyListState.animateScrollToItem(4) }
                                                4 -> coroutineScope.launch { lazyListState.animateScrollToItem(5) }
                                            }
                                        }
                                        .testTag("tab_profile_$idx")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = title,
                                            tint = if (isSelected) Color(0xFF060709) else KaplanOrangePrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = title,
                                            color = if (isSelected) Color(0xFF060709) else Color(0xFFE5E7EB),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // =========================================================================
                    // 3. ROW 1: KİŞİSEL BİLGİLER (Left) & HESAP BİLGİLERİ (Right) SIDE-BY-SIDE
                    // =========================================================================
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Left Card: Kişisel Bilgiler
                            KaplanMetallicCard(
                                accentColor = KaplanOrangePrimary,
                                cornerRadius = 12.dp,
                                modifier = Modifier
                                    .weight(1.05f)
                                    .testTag("profile_personal_info_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = null,
                                            tint = KaplanOrangePrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "Kişisel Bilgiler",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    ProfileDetailRow(
                                        icon = Icons.Default.Person,
                                        label = "Ad Soyad",
                                        value = currentDisplayName,
                                        onClick = { showEditProfileDialog = true }
                                    )
                                    ProfileDetailRow(
                                        symbolText = "@",
                                        label = "Kullanıcı Adı",
                                        value = currentHandleDisplay,
                                        onClick = { showEditProfileDialog = true }
                                    )
                                    ProfileDetailRow(
                                        icon = Icons.Default.Email,
                                        label = "E-posta",
                                        value = currentEmail,
                                        onClick = { showEditProfileDialog = true }
                                    )
                                    ProfileDetailRow(
                                        icon = Icons.Default.Phone,
                                        label = "Telefon",
                                        value = editPhone.ifBlank { "Belirtilmedi" },
                                        onClick = { showEditProfileDialog = true }
                                    )
                                    ProfileDetailRow(
                                        icon = Icons.Default.Engineering,
                                        label = "Meslek",
                                        value = editProfession.ifBlank { "Belirtilmedi" },
                                        onClick = { showEditProfileDialog = true }
                                    )
                                    ProfileDetailRow(
                                        icon = Icons.Default.Business,
                                        label = "Firma / Kurum",
                                        value = editCompany.ifBlank { "Belirtilmedi" },
                                        onClick = { showEditProfileDialog = true }
                                    )
                                }
                            }

                            // Right Card: Hesap Bilgileri
                            KaplanMetallicCard(
                                accentColor = Color(0xFFFFB300),
                                cornerRadius = 12.dp,
                                modifier = Modifier
                                    .weight(0.95f)
                                    .testTag("profile_account_info_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(15.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFFFB300)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "i",
                                                color = Color(0xFF080B10),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 10.5.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "Hesap Bilgileri",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    // Kullanıcı ID with copy icon
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF17191F))
                                            .clickable {
                                                if (uiState.isSignedIn && !uiState.currentUid.isNullOrBlank()) {
                                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    val clip = ClipData.newPlainText("Kullanıcı ID", userIdFormatted)
                                                    clipboard.setPrimaryClip(clip)
                                                    Toast.makeText(context, "Kullanıcı ID kopyalandı: $userIdFormatted", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    startGoogleSignIn()
                                                }
                                            }
                                            .padding(horizontal = 7.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(
                                                imageVector = Icons.Default.Badge,
                                                contentDescription = null,
                                                tint = KaplanOrangePrimary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Column {
                                                Text("Kullanıcı ID", color = Color(0xFF9CA3AF), fontSize = 8.5.sp)
                                                Text(
                                                    text = userIdFormatted,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Kopyala",
                                            tint = Color(0xFF9CA3AF),
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }

                                    // Hesap Durumu
                                    val accountStatusLabel = when {
                                        !uiState.isSignedIn -> "Misafir"
                                        uiState.isSuspended -> "Askıda"
                                        uiState.profile?.deletionRequested == true -> "Silme Talebi"
                                        else -> "Aktif"
                                    }
                                    val accountStatusColor = when {
                                        !uiState.isSignedIn -> KaplanWarningAmber
                                        uiState.isSuspended -> KaplanErrorRed
                                        uiState.profile?.deletionRequested == true -> KaplanWarningAmber
                                        else -> KaplanSuccessGreen
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF17191F))
                                            .padding(horizontal = 7.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Verified,
                                                contentDescription = null,
                                                tint = KaplanOrangePrimary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Hesap Durumu", color = Color(0xFF9CA3AF), fontSize = 8.5.sp)
                                        }
                                        Text(accountStatusLabel, color = accountStatusColor, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                    }

                                    // Oluşturma Tarihi
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF17191F))
                                            .padding(horizontal = 7.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Schedule,
                                                contentDescription = null,
                                                tint = KaplanOrangePrimary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Oluşturma Tarihi", color = Color(0xFF9CA3AF), fontSize = 8.5.sp)
                                        }
                                        Text(membershipDateStr, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 9.5.sp)
                                    }

                                    // Google Bağlantısı
                                    val googleBadgeColor = if (uiState.isSignedIn) KaplanSuccessGreen else KaplanWarningAmber
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF17191F))
                                            .clickable {
                                                if (uiState.isSignedIn) {
                                                    Toast.makeText(context, "Google bağlantısı aktif", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    startGoogleSignIn()
                                                }
                                            }
                                            .padding(horizontal = 7.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("G", color = Color(0xFF4285F4), fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Google Bağlantısı", color = Color(0xFF9CA3AF), fontSize = 8.5.sp)
                                        }
                                        Surface(
                                            color = googleBadgeColor.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(4.dp),
                                            border = BorderStroke(0.8.dp, googleBadgeColor)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.5.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = if (uiState.isSignedIn) Icons.Default.Check else Icons.Default.Info,
                                                    contentDescription = null,
                                                    tint = googleBadgeColor,
                                                    modifier = Modifier.size(9.dp)
                                                )
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text(
                                                    text = if (uiState.isSignedIn) "Bağlı" else "Bağlı Değil",
                                                    color = googleBadgeColor,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    // Firebase Senk.
                                    val firebaseSyncColor = if (uiState.isSignedIn) KaplanSuccessGreen else KaplanWarningAmber
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF17191F))
                                            .clickable {
                                                val msg = if (uiState.isSignedIn) {
                                                    "Firebase bulut senkronizasyonu aktif"
                                                } else {
                                                    "Bulut senkronizasyonu için Google ile giriş yapın"
                                                }
                                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                            }
                                            .padding(horizontal = 7.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.CloudDone,
                                                contentDescription = null,
                                                tint = Color(0xFFFF9800),
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Firebase Senk.", color = Color(0xFF9CA3AF), fontSize = 8.5.sp)
                                        }
                                        Surface(
                                            color = firebaseSyncColor.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(4.dp),
                                            border = BorderStroke(0.8.dp, firebaseSyncColor)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.5.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = if (uiState.isSignedIn) Icons.Default.Check else Icons.Default.Info,
                                                    contentDescription = null,
                                                    tint = firebaseSyncColor,
                                                    modifier = Modifier.size(9.dp)
                                                )
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text(
                                                    text = if (uiState.isSignedIn) "Aktif" else "Pasif",
                                                    color = firebaseSyncColor,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // =========================================================================
                    // 4. ROW 2: HESAP BAĞLANTILARI (Left) & GÜVENLİK AYARLARI (Right)
                    // =========================================================================
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Left Card: Hesap Bağlantıları
                            KaplanMetallicCard(
                                accentColor = KaplanOrangePrimary,
                                cornerRadius = 12.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Link,
                                            contentDescription = null,
                                            tint = KaplanOrangePrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "Hesap Bağlantıları",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    ProfileConnectionRow(
                                        title = "Google ile Bağlı",
                                        statusText = if (uiState.isSignedIn) "Bağlı" else "Bağla",
                                        isOk = uiState.isSignedIn,
                                        onClick = {
                                            if (!uiState.isSignedIn) {
                                                startGoogleSignIn()
                                            } else {
                                                Toast.makeText(context, "Google kimlik doğrulaması bağlı ve aktif", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    )

                                    ProfileConnectionRow(
                                        title = "Firebase Senkronizasyonu",
                                        statusText = if (uiState.isSignedIn) "Aktif" else "Beklemede",
                                        isOk = uiState.isSignedIn,
                                        onClick = {
                                            if (uiState.isSignedIn) {
                                                Toast.makeText(context, "Firebase bulut veri senkronizasyonu aktif", Toast.LENGTH_SHORT).show()
                                            } else {
                                                startGoogleSignIn()
                                            }
                                        }
                                    )

                                    ProfileConnectionRow(
                                        title = "Bulut Yedekleme",
                                        statusText = if (uiState.isSignedIn) "Aktif" else "Yerel",
                                        isOk = uiState.isSignedIn,
                                        onClick = {
                                            val msg = if (uiState.isSignedIn) {
                                                "Profil verileri Firestore ile senkronize ediliyor"
                                            } else {
                                                "Hesap verileri yalnızca bu cihazda saklanıyor; bulut için Google ile giriş yapın"
                                            }
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                            }

                            // Right Card: Güvenlik Ayarları
                            KaplanMetallicCard(
                                accentColor = Color(0xFFD4D8DF),
                                cornerRadius = 12.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Security,
                                            contentDescription = null,
                                            tint = KaplanOrangePrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "Güvenlik Ayarları",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    // Şifre Değiştir
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { showPasswordDialog = true }
                                            .padding(vertical = 3.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFD4D8DF), modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Şifre Değiştir", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                                        }
                                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFF9CA3AF), modifier = Modifier.size(13.dp))
                                    }

                                    // 2FA Toggle
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Default.Security, contentDescription = null, tint = KaplanSuccessGreen, modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("İki Aşamalı Doğrulama (2FA)", color = Color.White, fontSize = 9.5.sp)
                                        }
                                        Switch(
                                            checked = is2FaEnabled,
                                            onCheckedChange = {
                                                is2FaEnabled = it
                                                profilePrefs.saveSecurityToggles(uiState.currentUid, is2FaEnabled, isBiometricEnabled, isFaceUnlockEnabled)
                                                Toast.makeText(context, if (it) "2FA doğrulama tercihi kaydedildi" else "2FA tercihi kapatıldı", Toast.LENGTH_SHORT).show()
                                            },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color(0xFF060709),
                                                checkedTrackColor = KaplanSuccessGreen,
                                                uncheckedThumbColor = Color(0xFF9CA3AF),
                                                uncheckedTrackColor = Color(0xFF23262E)
                                            ),
                                            modifier = Modifier.size(34.dp, 22.dp)
                                        )
                                    }

                                    // Biyometrik Giriş Toggle (Hardware checked)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Default.Fingerprint, contentDescription = null, tint = if (hasFingerprintSensor) KaplanSuccessGreen else Color(0xFF7D8594), modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Biyometrik Giriş (Parmak İzi)", color = Color.White, fontSize = 9.5.sp)
                                        }
                                        Switch(
                                            checked = isBiometricEnabled,
                                            onCheckedChange = {
                                                if (hasFingerprintSensor) {
                                                    isBiometricEnabled = it
                                                    profilePrefs.saveSecurityToggles(uiState.currentUid, is2FaEnabled, isBiometricEnabled, isFaceUnlockEnabled)
                                                    Toast.makeText(context, if (it) "Parmak izi kilidi tercihi kaydedildi" else "Parmak izi tercihi kapatıldı", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    isBiometricEnabled = false
                                                    Toast.makeText(context, "Bu cihazda biyometrik parmak izi donanımı algılanmadı", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color(0xFF060709),
                                                checkedTrackColor = KaplanSuccessGreen,
                                                uncheckedThumbColor = Color(0xFF9CA3AF),
                                                uncheckedTrackColor = Color(0xFF23262E)
                                            ),
                                            modifier = Modifier.size(34.dp, 22.dp)
                                        )
                                    }

                                    // Yüz Tanıma Toggle (Hardware checked)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Default.Face, contentDescription = null, tint = if (hasFaceUnlockSensor) KaplanSuccessGreen else Color(0xFF7D8594), modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Yüz Tanıma ile Giriş", color = Color(0xFF9CA3AF), fontSize = 9.5.sp)
                                        }
                                        Switch(
                                            checked = isFaceUnlockEnabled,
                                            onCheckedChange = {
                                                if (hasFaceUnlockSensor) {
                                                    isFaceUnlockEnabled = it
                                                    profilePrefs.saveSecurityToggles(uiState.currentUid, is2FaEnabled, isBiometricEnabled, isFaceUnlockEnabled)
                                                    Toast.makeText(context, if (it) "Yüz tanıma tercihi kaydedildi" else "Yüz tanıma kapatıldı", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    isFaceUnlockEnabled = false
                                                    Toast.makeText(context, "Bu cihazda biyometrik yüz tanıma sensörü bulunmuyor", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color(0xFF060709),
                                                checkedTrackColor = KaplanSuccessGreen,
                                                uncheckedThumbColor = Color(0xFF7D8594),
                                                uncheckedTrackColor = Color(0xFF23262E)
                                            ),
                                            modifier = Modifier.size(34.dp, 22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // =========================================================================
                    // 5. ROW 3: OTURUM YÖNETİMİ (Left) & HESAP İŞLEMLERİ (Right)
                    // =========================================================================
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Left Card: Oturum Yönetimi
                            KaplanMetallicCard(
                                accentColor = KaplanOrangePrimary,
                                cornerRadius = 12.dp,
                                modifier = Modifier.weight(1.05f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Devices,
                                            contentDescription = null,
                                            tint = KaplanOrangePrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "Oturum Yönetimi",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    // Bu Cihaz (Gerçek donanım + oturum durumu)
                                    val deviceBadgeColor = if (uiState.isSignedIn) KaplanSuccessGreen else KaplanWarningAmber
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { showSessionDetailDialog = currentDeviceTitle }
                                            .padding(vertical = 3.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Default.Smartphone, contentDescription = null, tint = deviceBadgeColor, modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(currentDeviceTitle, color = Color.White, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Surface(
                                            color = deviceBadgeColor.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(4.dp),
                                            border = BorderStroke(0.8.dp, deviceBadgeColor)
                                        ) {
                                            Text(
                                                text = if (uiState.isSignedIn) "Aktif" else "Yerel",
                                                color = deviceBadgeColor,
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.5.dp)
                                            )
                                        }
                                    }

                                    // Son Giriş Zamanı (Firebase Auth / Firestore gerçek zaman damgası)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { showSessionDetailDialog = currentDeviceTitle }
                                            .padding(vertical = 3.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Default.Schedule, contentDescription = null, tint = Color(0xFF9CA3AF), modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Son Giriş", color = Color(0xFFD4D8DF), fontSize = 9.5.sp, maxLines = 1)
                                        }
                                        Text(lastSignInStr, color = Color(0xFF9CA3AF), fontSize = 8.sp)
                                    }

                                    // Kimlik Sağlayıcı
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { showSessionDetailDialog = currentDeviceTitle }
                                            .padding(vertical = 3.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Default.Security, contentDescription = null, tint = Color(0xFF9CA3AF), modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Sağlayıcı", color = Color(0xFFD4D8DF), fontSize = 9.5.sp, maxLines = 1)
                                        }
                                        Text(firebaseProviderLabel, color = Color(0xFF9CA3AF), fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }

                            // Right Card: Hesap İşlemleri (3 Action Buttons)
                            KaplanMetallicCard(
                                accentColor = KaplanErrorRed,
                                cornerRadius = 12.dp,
                                modifier = Modifier.weight(0.95f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = null,
                                            tint = KaplanOrangePrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "Hesap İşlemleri",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    // 1. Oturumu Kapat / Google ile Giriş Yap
                                    Surface(
                                        color = Color(0xFF17191F),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, KaplanOrangePrimary.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                if (uiState.isSignedIn) {
                                                    showSignOutConfirmDialog = true
                                                } else {
                                                    startGoogleSignIn()
                                                }
                                            }
                                            .testTag("btn_profile_sign_out")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                                    contentDescription = null,
                                                    tint = KaplanOrangePrimary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = if (uiState.isSignedIn) "Oturumu Kapat" else "Google ile Giriş Yap",
                                                    color = Color.White,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(13.dp))
                                        }
                                    }

                                    // 2. Hesap Silme Talebi
                                    val deletionPending = uiState.profile?.deletionRequested == true
                                    Surface(
                                        color = Color(0xFF2B0E12),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, KaplanErrorRed.copy(alpha = 0.8f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                if (!uiState.isSignedIn) {
                                                    Toast.makeText(context, "Hesap silme talebi için önce Google ile giriş yapın", Toast.LENGTH_SHORT).show()
                                                } else if (deletionPending) {
                                                    onCancelDeletion()
                                                } else {
                                                    showDeleteRequestDialog = true
                                                }
                                            }
                                            .testTag("btn_profile_delete_account")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteForever,
                                                    contentDescription = null,
                                                    tint = KaplanErrorRed,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = if (deletionPending) "Silme Talebini İptal Et" else "Hesap Silme Talebi",
                                                    color = KaplanErrorRed,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = KaplanErrorRed, modifier = Modifier.size(13.dp))
                                        }
                                    }

                                    // 3. Hesap Verilerini Dışa Aktar
                                    Surface(
                                        color = Color(0xFF17191F),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, Color(0xFF9CA3AF).copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { showExportDataDialog = true }
                                            .testTag("btn_profile_export_data")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Download,
                                                    contentDescription = null,
                                                    tint = Color(0xFFD4D8DF),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text("Hesap Verilerini Dışa Aktar", color = Color(0xFFD4D8DF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFFD4D8DF), modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Admin Panel Jump Card (shown only if verified admin)
                    if (uiState.isAdmin) {
                        item(key = "membership_admin_card_item") {
                            KaplanMetallicCard(
                                accentColor = Color(0xFF9333EA),
                                cornerRadius = 12.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("membership_admin_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onOpenAdminPanel)
                                        .padding(14.dp)
                                        .testTag("btn_open_admin_panel"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.AdminPanelSettings,
                                            contentDescription = null,
                                            tint = Color(0xFFA855F7),
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text("Yönetici Kontrol Paneli", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text("Kullanıcılar, askıya alma, sistem logları ve AI kotaları", color = Color(0xFF9CA3AF), fontSize = 11.sp)
                                        }
                                    }
                                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFFA855F7))
                                }
                            }
                        }
                    }

                    // =========================================================================
                    // 6. BOTTOM HESAP DURUMU CARD (Tüm mühendislik araçları ücretsiz ve sınırsız)
                    // =========================================================================
                    item {
                        KaplanMetallicCard(
                            accentColor = KaplanSuccessGreen,
                            cornerRadius = 14.dp,
                            modifier = Modifier.fillMaxWidth().testTag("profile_account_status_footer")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    // Green Gear Checkmark Badge
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    colors = listOf(
                                                        Color(0xFF2E7D32),
                                                        Color(0xFF111317)
                                                    )
                                                )
                                            )
                                            .border(1.3.dp, KaplanSuccessGreen, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Hesap Durumu Onaylı",
                                            tint = KaplanSuccessGreen,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column {
                                        Text(
                                            text = "Hesap Durumu",
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp
                                        )
                                        Text(
                                            text = "Tüm mühendislik araçları ücretsiz ve sınırsız kullanılabilir.",
                                            color = Color(0xFFD4D8DF),
                                            fontSize = 10.5.sp
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF14532D),
                                    border = BorderStroke(1.2.dp, Color(0xFF22C55E))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "👑 Ücretsiz Sürüm",
                                            color = Color(0xFF86EFAC),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }

            // Optional Embedded Bottom Bar (disabled when KaplanMekanikApp provides global bottom nav)
            if (showEmbeddedBottomBar) {
                Surface(
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                    color = Color(0xFF060709),
                    shadowElevation = 12.dp,
                    border = BorderStroke(1.2.dp, Color(0xFF3C414D)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .testTag("membership_bottom_nav_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF1D2028),
                                        Color(0xFF111317),
                                        Color(0xFF060709)
                                    )
                                )
                            )
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val bottomNavDestinations = listOf(
                            Triple("Ana Sayfa", Icons.Default.Home, 0),
                            Triple("Tüm Araçlar", Icons.Default.GridView, 1),
                            Triple("Not Defterim", Icons.Default.EditNote, 5),
                            Triple("Favoriler", Icons.Default.Favorite, 2),
                            Triple("Raporlar", Icons.Default.PictureAsPdf, 3),
                            Triple("Ayarlar", Icons.Default.Settings, 4)
                        )

                        bottomNavDestinations.forEach { (label, icon, tabIndex) ->
                            val isSelected = (label == "Ayarlar")
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .then(
                                        if (isSelected) {
                                            Modifier
                                                .background(
                                                    Brush.verticalGradient(
                                                        colors = listOf(
                                                            Color(0xFFFF9800).copy(alpha = 0.54f),
                                                            Color(0xFFFF6D00).copy(alpha = 0.25f),
                                                            Color(0xFF1A130C)
                                                        )
                                                    )
                                                )
                                                .border(
                                                    width = 1.4.dp,
                                                    brush = Brush.verticalGradient(
                                                        colors = listOf(Color(0xFFFFB300), Color(0xFFE65100))
                                                    ),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable {
                                        if (tabIndex == 4) onNavigateBack()
                                        else onSelectNavTab(tabIndex)
                                    }
                                    .testTag("bottom_nav_tab_$tabIndex")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.Center)
                                        .padding(horizontal = 1.dp, vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (isSelected) Color(0xFFFFA500) else Color(0xFFD4D8DF),
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = label,
                                        color = if (isSelected) Color(0xFFFFC15E) else Color(0xFFD4D8DF),
                                        fontSize = 8.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // =========================================================================
    // DIALOG 1: PROFİL DÜZENLEME MODALI
    // =========================================================================
    if (showEditProfileDialog) {
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 500.dp),
            containerColor = Color(0xFF111317),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Kişisel Bilgileri Düzenle", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Ad Soyad", color = Color(0xFF9CA3AF)) },
                        singleLine = true,
                        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                        modifier = Modifier.fillMaxWidth().testTag("input_edit_name")
                    )
                    OutlinedTextField(
                        value = editUsername,
                        onValueChange = { editUsername = it },
                        label = { Text("Kullanıcı Adı (@)", color = Color(0xFF9CA3AF)) },
                        singleLine = true,
                        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                        modifier = Modifier.fillMaxWidth().testTag("input_edit_username")
                    )
                    OutlinedTextField(
                        value = editPhone,
                        onValueChange = { editPhone = it },
                        label = { Text("Telefon Numarası", color = Color(0xFF9CA3AF)) },
                        singleLine = true,
                        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                        modifier = Modifier.fillMaxWidth().testTag("input_edit_phone")
                    )
                    OutlinedTextField(
                        value = editProfession,
                        onValueChange = { editProfession = it },
                        label = { Text("Meslek / Ünvan", color = Color(0xFF9CA3AF)) },
                        singleLine = true,
                        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                        modifier = Modifier.fillMaxWidth().testTag("input_edit_profession")
                    )
                    OutlinedTextField(
                        value = editCompany,
                        onValueChange = { editCompany = it },
                        label = { Text("Firma / Kurum", color = Color(0xFF9CA3AF)) },
                        singleLine = true,
                        colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                        modifier = Modifier.fillMaxWidth().testTag("input_edit_company")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        profilePrefs.saveProfileExtras(
                            uid = uiState.currentUid,
                            username = editUsername.trim().removePrefix("@"),
                            phone = editPhone.trim()
                        )
                        if (uiState.isSignedIn) {
                            onUpdateProfile(editName.trim(), editProfession.trim(), editCompany.trim())
                            Toast.makeText(context, "Profil bilgileri güncellendi", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Yerel iletişim bilgileri kaydedildi; Ad/Firma bulut kaydı için Google ile giriş yapın", Toast.LENGTH_SHORT).show()
                        }
                        showEditProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary),
                    modifier = Modifier.defaultMinSize(minHeight = 44.dp).testTag("btn_save_profile_dialog")
                ) {
                    Text("Kaydet", color = Color(0xFF080B10), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("İptal", color = Color.White)
                }
            }
        )
    }

    // =========================================================================
    // DIALOG 2: FOTOĞRAF DEĞİŞTİRME MODALI (Android Photo Picker + Simge Seçimi)
    // =========================================================================
    if (showChangePhotoDialog) {
        val avatarChoices = listOf(
            Triple(0, "Kaplan Logo", R.drawable.ic_kaplan_logo),
            Triple(1, "Kaplan AI", R.drawable.img_cat_ai),
            Triple(2, "Amblem", R.drawable.ic_kaplan_emblem)
        )
        AlertDialog(
            onDismissRequest = { showChangePhotoDialog = false },
            containerColor = Color(0xFF111317),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Profil Fotoğrafı Seç", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            showChangePhotoDialog = false
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp).testTag("btn_pick_gallery_photo")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color(0xFF080B10), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Galeriden Fotoğraf Seç", color = Color(0xFF080B10), fontWeight = FontWeight.Bold)
                    }
                    if (selectedPhotoPath.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                selectedPhotoPath = ""
                                profilePrefs.savePhoto(uiState.currentUid, "", selectedAvatarIndex)
                                Toast.makeText(context, "Özel profil fotoğrafı kaldırıldı", Toast.LENGTH_SHORT).show()
                            },
                            border = BorderStroke(1.dp, KaplanErrorRed.copy(alpha = 0.8f)),
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp)
                        ) {
                            Text("Galeriden Seçili Fotoğrafı Kaldır", color = KaplanErrorRed, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
                        }
                    }
                    Text(
                        text = "Veya profil simgesi seçin:",
                        color = Color(0xFFD4D8DF),
                        fontSize = 12.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        avatarChoices.forEach { (i, title, drawableRes) ->
                            val isSel = selectedPhotoPath.isBlank() && selectedAvatarIndex == i
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) KaplanOrangePrimary.copy(alpha = 0.2f) else Color(0xFF17191F))
                                    .border(1.2.dp, if (isSel) KaplanOrangePrimary else Color(0xFF2D3139), RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedAvatarIndex = i
                                        selectedPhotoPath = ""
                                    }
                                    .padding(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(KaplanObsidianBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = drawableRes),
                                        contentDescription = title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(34.dp).clip(CircleShape)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(title, color = if (isSel) KaplanOrangePrimary else Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        profilePrefs.savePhoto(uiState.currentUid, selectedPhotoPath, selectedAvatarIndex)
                        showChangePhotoDialog = false
                        Toast.makeText(context, "Profil görseli kaydedildi", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary)
                ) {
                    Text("Uygula", color = Color(0xFF060709), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePhotoDialog = false }) {
                    Text("Kapat", color = Color.White)
                }
            }
        )
    }

    // =========================================================================
    // DIALOG 3: ŞİFRE VE GOOGLE HESAP GÜVENLİĞİ MODALI
    // =========================================================================
    if (showPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            containerColor = Color(0xFF111317),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VpnKey, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Hesap Güvenliği ve Şifre", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (uiState.isSignedIn) {
                            "Bu uygulama Google OAuth 2.0 kimlik doğrulaması ($currentEmail) ile korunmaktadır. Şifre ve iki aşamalı doğrulama işlemleri Google Hesap Güvenliği üzerinden yönetilir."
                        } else {
                            "Şu anda misafir modundasınız. Hesap güvenliği ve şifre ayarlarını yönetmek için Google hesabınızla giriş yapın."
                        },
                        color = Color(0xFFD4D8DF),
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPasswordDialog = false
                        if (uiState.isSignedIn) {
                            val secIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://myaccount.google.com/security"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { context.startActivity(secIntent) }
                                .onFailure { Toast.makeText(context, "Tarayıcı açılamadı", Toast.LENGTH_SHORT).show() }
                        } else {
                            startGoogleSignIn()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary)
                ) {
                    Text(
                        text = if (uiState.isSignedIn) "Google Güvenliğini Aç" else "Google ile Giriş Yap",
                        color = Color(0xFF060709),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) {
                    Text("Kapat", color = Color.White)
                }
            }
        )
    }

    // =========================================================================
    // DIALOG 4: OTURUM KAPATMA ONAYI
    // =========================================================================
    if (showSignOutConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirmDialog = false },
            containerColor = Color(0xFF111317),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Oturumu Kapat", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Text(
                    text = "Google hesabınızdan ve bulut senkronizasyonundan çıkış yapılacaktır. Yerel kayıtlı notlarınız ve hesaplama geçmişiniz cihazınızda kalmaya devam eder.",
                    color = Color(0xFFD4D8DF),
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirmDialog = false
                        signOutUser(credentialManager, coroutineScope) {
                            onAuthFeedback("Oturum güvenle kapatıldı.", null)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary)
                ) {
                    Text("Çıkış Yap", color = Color(0xFF060709), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirmDialog = false }) {
                    Text("Vazgeç", color = Color.White)
                }
            }
        )
    }

    // =========================================================================
    // DIALOG 5: HESAP SİLME TALEBİ MODALI
    // =========================================================================
    if (showDeleteRequestDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteRequestDialog = false },
            containerColor = Color(0xFF220C10),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, tint = KaplanErrorRed, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Hesap Silme Talebi", color = KaplanErrorRed, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "DİKKAT: Bu işlem geri alınamaz. Bulut veritabanındaki üyelik profiliniz, AI sohbetleriniz ve bulut yedekleriniz silinecektir. Silme nedeninizi belirtebilirsiniz:",
                        color = Color(0xFFFECDD3),
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                    OutlinedTextField(
                        value = deletionReasonInput,
                        onValueChange = { deletionReasonInput = it },
                        label = { Text("Silme Nedeni (İsteğe Bağlı)", color = Color(0xFF9CA3AF)) },
                        colors = kaplanOutlinedFieldColors(focusColor = KaplanErrorRed),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteRequestDialog = false
                        onRequestDeletion(deletionReasonInput)
                        Toast.makeText(context, "Hesap silme talebiniz iletildi", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KaplanErrorRed)
                ) {
                    Text("Hesabımı Sil", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteRequestDialog = false }) {
                    Text("İptal", color = Color.White)
                }
            }
        )
    }

    // =========================================================================
    // DIALOG 6: HESAP VERİLERİNİ DIŞA AKTAR
    // =========================================================================
    if (showExportDataDialog) {
        AlertDialog(
            onDismissRequest = { showExportDataDialog = false },
            containerColor = Color(0xFF111317),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = KaplanOrangePrimary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Hesap Verilerini Dışa Aktar", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Profil bilgileriniz, hesaplama oturumu özetleriniz ve kayıtlı teknik verileriniz güvenli bir metin belgesi olarak cihazınıza aktarılacaktır.",
                        color = Color(0xFFD4D8DF),
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                    Text(
                        text = "Dışa aktarılan dosya kişisel hesap ve mühendislik verilerinizi içerir. Devam etmek istiyor musunuz?",
                        color = Color(0xFF9CA3AF),
                        fontSize = 11.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExportDataDialog = false
                        val exportText = buildString {
                            appendLine("==============================================")
                            appendLine("KAPLAN MEKANİK PRO - HESAP VERİ ÖZETİ")
                            appendLine("==============================================")
                            appendLine("Ad Soyad: $currentDisplayName")
                            appendLine("Kullanıcı ID: $userIdFormatted")
                            appendLine("Kullanıcı Adı: $currentHandleDisplay")
                            appendLine("E-posta: $currentEmail")
                            appendLine("Telefon: ${editPhone.ifBlank { "Belirtilmedi" }}")
                            appendLine("Meslek: ${editProfession.ifBlank { "Belirtilmedi" }}")
                            appendLine("Firma / Kurum: ${editCompany.ifBlank { "Belirtilmedi" }}")
                            appendLine("Oluşturma Tarihi: $membershipDateStr")
                            appendLine("Son Giriş: $lastSignInStr")
                            appendLine("Hesap Durumu: ${if (uiState.isSignedIn) "Aktif (Ücretsiz Sürüm)" else "Misafir Modu (Ücretsiz Sürüm)"}")
                            appendLine("Cihaz Bilgisi: $currentDeviceTitle")
                            appendLine("Senkronizasyon: ${if (uiState.isSignedIn) "Firebase ($firebaseProviderLabel)" else "Yalnızca Yerel Cihaz"}")
                            appendLine("Dışa Aktarma Zamanı: ${SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault()).format(Date())}")
                            appendLine("==============================================")
                        }
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Kaplan Mekanik Pro - Hesap Verileri")
                            putExtra(Intent.EXTRA_TEXT, exportText)
                        }
                        val chooser = Intent.createChooser(sendIntent, "Hesap Verilerini Dışa Aktar")
                        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        try {
                            context.startActivity(chooser)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Paylaşım uygulaması bulunamadı", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary)
                ) {
                    Text("Dışa Aktar", color = Color(0xFF060709), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDataDialog = false }) {
                    Text("İptal", color = Color.White)
                }
            }
        )
    }

    // =========================================================================
    // DIALOG 7: OTURUM DETAYI MODALI
    // =========================================================================
    if (showSessionDetailDialog != null) {
        AlertDialog(
            onDismissRequest = { showSessionDetailDialog = null },
            containerColor = Color(0xFF111317),
            title = {
                Text("Oturum Detayı", color = Color.White, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Cihaz: ${showSessionDetailDialog.orEmpty()}", color = KaplanOrangePrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(
                        text = if (uiState.isSignedIn) "Durum: Doğrulanmış Aktif Oturum" else "Durum: Yerel Misafir Oturumu",
                        color = if (uiState.isSignedIn) KaplanSuccessGreen else KaplanWarningAmber,
                        fontSize = 12.sp
                    )
                    Text("Son Giriş: $lastSignInStr", color = Color(0xFF9CA3AF), fontSize = 11.5.sp)
                    Text("Sağlayıcı: $firebaseProviderLabel", color = Color(0xFF9CA3AF), fontSize = 11.5.sp)
                }
            },
            confirmButton = {
                if (uiState.isSignedIn) {
                    Button(
                        onClick = {
                            showSessionDetailDialog = null
                            showSignOutConfirmDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary)
                    ) {
                        Text("Oturumu Kapat", color = Color(0xFF060709), fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    }
                } else {
                    Button(
                        onClick = {
                            showSessionDetailDialog = null
                            startGoogleSignIn()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary)
                    ) {
                        Text("Google ile Giriş Yap", color = Color(0xFF060709), fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showSessionDetailDialog = null }) {
                    Text("Kapat", color = Color.White)
                }
            }
        )
    }
}

private fun copyProfilePhotoToAppFiles(context: Context, uid: String?, uri: Uri): String? {
    return runCatching {
        val dir = File(context.filesDir, "avatars")
        if (!dir.exists()) dir.mkdirs()
        val key = uid?.takeIf { it.isNotBlank() }?.filter { it.isLetterOrDigit() } ?: "guest"
        val outFile = File(dir, "avatar_$key.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output)
            }
        } ?: return null
        if (outFile.exists() && outFile.length() > 0L) outFile.absolutePath else null
    }.getOrNull()
}

// =========================================================================
// HELPER COMPOSABLES: Detail Row, Connection Row, Technical Gears Art
// =========================================================================

@Composable
private fun ProfileDetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    symbolText: String? = null,
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF17191F))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = KaplanOrangePrimary,
                    modifier = Modifier.size(12.dp)
                )
            } else if (symbolText != null) {
                Text(
                    text = symbolText,
                    color = KaplanOrangePrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.width(12.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column {
                Text(label, color = Color(0xFF9CA3AF), fontSize = 8.5.sp)
                Text(
                    text = value,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = Color(0xFF7D8594),
            modifier = Modifier.size(12.dp)
        )
    }
}

@Composable
private fun ProfileConnectionRow(
    title: String,
    statusText: String,
    isOk: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                color = if (isOk) KaplanSuccessGreen.copy(alpha = 0.2f) else KaplanWarningAmber.copy(alpha = 0.2f),
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(0.8.dp, if (isOk) KaplanSuccessGreen else KaplanWarningAmber)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = if (isOk) KaplanSuccessGreen else KaplanWarningAmber,
                        modifier = Modifier.size(9.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = statusText,
                        color = if (isOk) KaplanSuccessGreen else KaplanWarningAmber,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.width(3.dp))
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFF9CA3AF), modifier = Modifier.size(11.dp))
        }
    }
}

/**
 * Technical Blueprint Drawing overlay for Hero Card (3D Gears & Deep Groove Bearings art)
 */
@Composable
private fun ProfileHeroBlueprintGearsArt(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Subtle blueprint grid
        val step = 16.dp.toPx()
        var gx = 0f
        while (gx < w) {
            drawLine(Color(0xFF1D2028), Offset(gx, 0f), Offset(gx, h), strokeWidth = 0.8f)
            gx += step
        }
        var gy = 0f
        while (gy < h) {
            drawLine(Color(0xFF1D2028), Offset(0f, gy), Offset(w, gy), strokeWidth = 0.8f)
            gy += step
        }

        // Bearing 1 (Large outer bearing on top right)
        val b1Center = Offset(w * 0.75f, h * 0.42f)
        val b1OuterR = 34.dp.toPx()
        val b1InnerR = 18.dp.toPx()

        drawCircle(Color(0xFFD4D8DF).copy(alpha = 0.35f), radius = b1OuterR, center = b1Center, style = Stroke(width = 1.4f))
        drawCircle(Color(0xFFD4D8DF).copy(alpha = 0.25f), radius = b1InnerR, center = b1Center, style = Stroke(width = 1.2f))

        // Bearing balls
        val ballCount = 8
        val ballTrackR = (b1OuterR + b1InnerR) / 2f
        for (i in 0 until ballCount) {
            val ang = i * 2 * PI / ballCount
            val bx = b1Center.x + cos(ang).toFloat() * ballTrackR
            val by = b1Center.y + sin(ang).toFloat() * ballTrackR
            drawCircle(Color(0xFFE5E7EB).copy(alpha = 0.6f), radius = 5.dp.toPx(), center = Offset(bx, by))
            drawCircle(Color(0xFFD4D8DF), radius = 5.dp.toPx(), center = Offset(bx, by), style = Stroke(width = 1f))
        }

        // Meshing Spur Gear 2 (Lower left)
        val g2Center = Offset(w * 0.28f, h * 0.75f)
        val g2Radius = 26.dp.toPx()
        drawCircle(
            color = Color(0xFFF97316).copy(alpha = 0.4f),
            radius = g2Radius,
            center = g2Center,
            style = Stroke(width = 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 3f), 0f))
        )
        drawCircle(
            color = Color(0xFFF97316).copy(alpha = 0.3f),
            radius = g2Radius * 0.35f,
            center = g2Center,
            style = Stroke(width = 1f)
        )
    }
}
