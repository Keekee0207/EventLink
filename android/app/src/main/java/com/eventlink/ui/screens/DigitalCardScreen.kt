package com.eventlink.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eventlink.ui.theme.*
import com.google.firebase.auth.FirebaseAuth
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import org.json.JSONObject

data class CardTheme(
    val id: String,
    val name: String,
    val gradient: List<Color>,
    val textColor: Color,
    val accentColor: Color
)

private val CARD_THEMES = listOf(
    CardTheme(
        id = "frosted_coral",
        name = "Frosted Coral",
        gradient = listOf(Color(0xFFFFFFFF), Color(0xFFFCEEE9)),
        textColor = Color(0xFF1C1B1F),
        accentColor = Color(0xFFF47C5D)
    ),
    CardTheme(
        id = "midnight_slate",
        name = "Midnight Slate",
        gradient = listOf(Color(0xFF1C1B1F), Color(0xFF2D2B38)),
        textColor = Color(0xFFFFFFFF),
        accentColor = Color(0xFFFFB88C)
    ),
    CardTheme(
        id = "lavender_mist",
        name = "Lavender Mist",
        gradient = listOf(Color(0xFFEDE8F7), Color(0xFFF7F5FC)),
        textColor = Color(0xFF1C1B1F),
        accentColor = Color(0xFF8E70B6)
    ),
    CardTheme(
        id = "warm_sunset",
        name = "Warm Sunset",
        gradient = listOf(Color(0xFFF47C5D), Color(0xFFFFB88C)),
        textColor = Color(0xFFFFFFFF),
        accentColor = Color(0xFF1C1B1F)
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DigitalCardScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("eventlink_profile_prefs", Context.MODE_PRIVATE) }

    var name by remember { mutableStateOf(prefs.getString("name", "EventLink User") ?: "EventLink User") }
    var role by remember { mutableStateOf(prefs.getString("role", "Builder & Innovator") ?: "Builder & Innovator") }
    var company by remember { mutableStateOf(prefs.getString("company", "") ?: "") }
    var bio by remember { mutableStateOf(prefs.getString("bio", "") ?: "") }
    var phone by remember { mutableStateOf(prefs.getString("phone", "") ?: "") }
    var linkedin by remember { mutableStateOf(prefs.getString("linkedin", "") ?: "") }
    var customHandle by remember { mutableStateOf(prefs.getString("custom_handle", "") ?: "") }
    var linkCopiedMsg by remember { mutableStateOf<String?>(null) }
    var selectedThemeIdx by remember { mutableStateOf(prefs.getInt("theme_idx", 0)) }
    var isEditing by remember { mutableStateOf(false) }

    val auth = remember { FirebaseAuth.getInstance() }
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    var authEmail by remember { mutableStateOf("") }
    var authPassword by remember { mutableStateOf("") }
    var authMessage by remember { mutableStateOf<String?>(null) }

    val theme = CARD_THEMES.getOrElse(selectedThemeIdx) { CARD_THEMES[0] }

    val qrPayload = remember(name, role, company, phone, linkedin) {
        JSONObject().apply {
            put("type", "eventlink_profile")
            put("name", name.trim())
            put("designation", if (company.isNotBlank()) "${role.trim()} at ${company.trim()}" else role.trim())
            put("contactNumber", phone.trim())
            put("linkedinUrl", linkedin.trim())
        }.toString()
    }

    val qrBitmap = remember(qrPayload) {
        generateQrBitmap(qrPayload, 512)
    }

    Scaffold(
        containerColor = BackgroundCanvas,
        topBar = {
            TopAppBar(
                title = { Text("My Digital Card", fontWeight = FontWeight.Bold, color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        shareCardImage(context, name, role, company, phone, linkedin, theme)
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share Card Image", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Custom Digital Card Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(theme.gradient))
                    .border(1.dp, DarkBlockBorder, RoundedCornerShape(28.dp))
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = name.ifBlank { "Your Name" },
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = theme.textColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (company.isNotBlank()) "$role • $company" else role,
                        fontSize = 14.sp,
                        color = theme.textColor.copy(alpha = 0.8f)
                    )
                    if (bio.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = bio,
                            fontSize = 12.sp,
                            color = theme.textColor.copy(alpha = 0.75f)
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))

                    if (qrBitmap != null) {
                        Box(
                            modifier = Modifier
                                .size(190.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Unique EventLink QR Code",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Scan with EventLink to connect instantly",
                        fontSize = 12.sp,
                        color = theme.textColor.copy(alpha = 0.75f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Theme Selector
            Text(
                text = "Card Theme",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CARD_THEMES.forEachIndexed { index, item ->
                    val isSelected = index == selectedThemeIdx
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                selectedThemeIdx = index
                                prefs.edit().putInt("theme_idx", index).apply()
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(item.gradient))
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) PurplePrimary else DarkBlockBorder,
                                    shape = CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.name.split(" ").first(),
                            fontSize = 11.sp,
                            color = if (isSelected) PurplePrimary else TextMuted,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Edit Profile Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (isEditing) {
                            prefs.edit()
                                .putString("name", name)
                                .putString("role", role)
                                .putString("company", company)
                                .putString("bio", bio)
                                .putString("phone", phone)
                                .putString("linkedin", linkedin)
                                .apply()
                        }
                        isEditing = !isEditing
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isEditing) "Save Details" else "Edit Details", color = Color.White)
                }

                OutlinedButton(
                    onClick = {
                        shareCardImage(context, name, role, company, phone, linkedin, theme)
                    },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Share Card", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                }
            }

            if (isEditing) {
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Role / Designation") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Company / Organization") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio (e.g. Building AI tools & communities)") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = linkedin, onValueChange = { linkedin = it }, label = { Text("LinkedIn URL") }, modifier = Modifier.fillMaxWidth())
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Custom Digital Link Generator
            val effectiveHandle = customHandle.ifBlank {
                name.trim().lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
                    .ifBlank { "user" }
            }
            val customDigitalLink = "https://eventlink.app/u/$effectiveHandle?theme=${theme.id}"

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(SurfaceCard)
                    .border(1.dp, DarkBlockBorder, RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Custom Digital Card Link",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Create your own shareable digital business card link to send to anyone.",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = customHandle,
                        onValueChange = {
                            customHandle = it
                            prefs.edit().putString("custom_handle", it).apply()
                        },
                        label = { Text("Custom Handle (e.g. alex-rivera)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = customDigitalLink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PurplePrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("EventLink Digital Card", customDigitalLink))
                                linkCopiedMsg = "Link copied to clipboard."
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Copy Link", color = TextPrimary)
                        }
                        Button(
                            onClick = {
                                val shareMsg = "Connect with me on EventLink ($name - $role): $customDigitalLink"
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareMsg)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Digital Card Link"))
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Share Link", color = Color.White)
                        }
                    }
                    if (linkCopiedMsg != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = linkCopiedMsg ?: "", fontSize = 12.sp, color = PurplePrimary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Account & Cloud Sync Section (Sign In / Sign Out / Switch Account)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(SurfaceCard)
                    .border(1.dp, DarkBlockBorder, RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Account & Cloud Sync",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (currentUser != null) {
                        Text(
                            text = "Signed in as ${currentUser?.email ?: "EventLink User"}",
                            fontSize = 13.sp,
                            color = TextMuted
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                auth.signOut()
                                currentUser = null
                                authMessage = "Signed out. You can now sign in with a different account."
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Sign Out / Switch Account", color = PurplePrimary, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        OutlinedTextField(
                            value = authEmail,
                            onValueChange = { authEmail = it },
                            label = { Text("Email") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = authPassword,
                            onValueChange = { authPassword = it },
                            label = { Text("Password") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (authEmail.isNotBlank() && authPassword.length >= 6) {
                                        auth.signInWithEmailAndPassword(authEmail.trim(), authPassword)
                                            .addOnSuccessListener { res ->
                                                currentUser = res.user
                                                authMessage = "Signed in successfully."
                                            }
                                            .addOnFailureListener { e ->
                                                authMessage = e.localizedMessage ?: "Sign in failed."
                                            }
                                    } else {
                                        authMessage = "Enter a valid email and 6+ character password."
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Sign In", color = Color.White)
                            }
                            OutlinedButton(
                                onClick = {
                                    if (authEmail.isNotBlank() && authPassword.length >= 6) {
                                        auth.createUserWithEmailAndPassword(authEmail.trim(), authPassword)
                                            .addOnSuccessListener { res ->
                                                currentUser = res.user
                                                authMessage = "Account created and signed in."
                                            }
                                            .addOnFailureListener { e ->
                                                authMessage = e.localizedMessage ?: "Registration failed."
                                            }
                                    } else {
                                        authMessage = "Enter a valid email and 6+ character password."
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Register", color = TextPrimary)
                            }
                        }
                    }

                    if (authMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = authMessage ?: "",
                            fontSize = 12.sp,
                            color = PurplePrimary
                        )
                    }
                }
            }
        }
    }
}

private fun generateQrBitmap(content: String, size: Int): Bitmap? {
    return try {
        val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
        for (x in 0 until size) {
            for (y in 0 until size) {
                bitmap.setPixel(x, y, if (bitMatrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
            }
        }
        bitmap
    } catch (e: Exception) {
        null
    }
}

private fun shareCardImage(
    context: Context,
    name: String,
    role: String,
    company: String,
    phone: String,
    linkedin: String,
    theme: CardTheme
) {
    try {
        val width = 1080
        val height = 640
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val startColor = android.graphics.Color.argb(
            (theme.gradient.first().alpha * 255).toInt(),
            (theme.gradient.first().red * 255).toInt(),
            (theme.gradient.first().green * 255).toInt(),
            (theme.gradient.first().blue * 255).toInt()
        )
        val endColor = android.graphics.Color.argb(
            (theme.gradient.last().alpha * 255).toInt(),
            (theme.gradient.last().red * 255).toInt(),
            (theme.gradient.last().green * 255).toInt(),
            (theme.gradient.last().blue * 255).toInt()
        )
        val textCol = android.graphics.Color.argb(
            (theme.textColor.alpha * 255).toInt(),
            (theme.textColor.red * 255).toInt(),
            (theme.textColor.green * 255).toInt(),
            (theme.textColor.blue * 255).toInt()
        )

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), startColor, endColor, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 56f, 56f, bgPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textCol
            textSize = 64f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textCol
            alpha = 210
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textCol
            alpha = 190
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        canvas.drawText(name.ifBlank { "EventLink User" }, 72f, 150f, titlePaint)
        val roleLine = if (company.isNotBlank()) "$role • $company" else role
        canvas.drawText(roleLine, 72f, 215f, subPaint)

        var y = 340f
        if (phone.isNotBlank()) {
            canvas.drawText("Phone: $phone", 72f, y, detailPaint)
            y += 52f
        }
        if (linkedin.isNotBlank()) {
            canvas.drawText("LinkedIn: $linkedin", 72f, y, detailPaint)
        }
        canvas.drawText("EventLink Digital Card", 72f, 565f, detailPaint)

        val cacheDir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(cacheDir, "eventlink_digital_card.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Here is my EventLink Digital Card ($name)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Digital Card"))
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
