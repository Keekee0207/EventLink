package com.eventlink.ui.screens

import android.Manifest
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.eventlink.model.Person
import com.eventlink.network.GeminiService
import com.eventlink.repository.EventLinkRepository
import com.eventlink.util.PhotoStorageHelper
import com.eventlink.util.SpeechToTextHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPersonScreen(
    eventId: String,
    onBackClick: () -> Unit,
    onPersonAdded: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var designation by remember { mutableStateOf("") }
    var linkedinUrl by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var contactNumber by remember { mutableStateOf("") }
    var photoUriString by remember { mutableStateOf<String?>(null) }
    var voiceTranscript by remember { mutableStateOf("") }

    var isRecording by remember { mutableStateOf(false) }
    var isAiParsing by remember { mutableStateOf(false) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    // Speech to Text Helper setup
    val speechHelper = remember {
        SpeechToTextHelper(
            context = context,
            onResult = { transcript ->
                voiceTranscript = transcript
                isRecording = false
                Toast.makeText(context, "Voice recorded! Auto-parsing with Gemini...", Toast.LENGTH_SHORT).show()
                
                // Trigger Gemini Parsing automatically
                scope.launch {
                    isAiParsing = true
                    val result = GeminiService.parseVoiceNote(transcript)
                    isAiParsing = false
                    result.onSuccess { parsed ->
                        if (parsed.name.isNotEmpty()) name = parsed.name
                        if (parsed.designation.isNotEmpty()) designation = parsed.designation
                        if (parsed.description.isNotEmpty()) description = parsed.description
                        Toast.makeText(context, "Contact parsed successfully by AI!", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        Toast.makeText(context, "AI Parsing note: ${err.message}", Toast.LENGTH_LONG).show()
                    }
                }
            },
            onError = { err ->
                isRecording = false
                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
            },
            onListeningStateChanged = { listening ->
                isRecording = listening
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            speechHelper.destroy()
        }
    }

    // Permission Launcher for Audio Recording
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            speechHelper.startListening()
        } else {
            Toast.makeText(context, "Audio recording permission required.", Toast.LENGTH_SHORT).show()
        }
    }

    // Camera Launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraUri != null) {
            val savedPath = PhotoStorageHelper.saveImageToInternalStorage(context, tempCameraUri!!)
            photoUriString = savedPath ?: tempCameraUri.toString()
        }
    }

    // Gallery Launcher
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            val savedPath = PhotoStorageHelper.saveImageToInternalStorage(context, it)
            photoUriString = savedPath ?: it.toString()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Person Met", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // --- 1. VOICE NOTE / HANDS-FREE SECTION ---
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Hands-Free Voice Entry", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Speak naturally (e.g. \"Met Ankit at AI booth. He is building a RAG product and needs a senior backend engineer\"). Gemini AI will fill the fields for you!",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ElevatedButton(
                            onClick = {
                                if (isRecording) {
                                    speechHelper.stopListening()
                                } else {
                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            colors = ButtonDefaults.elevatedButtonColors(
                                containerColor = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(
                                if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = "Record",
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (isRecording) "Stop Listening" else "Record Voice Note",
                                color = Color.White
                            )
                        }
                    }

                    AnimatedVisibility(visible = isAiParsing) {
                        Row(
                            modifier = Modifier.padding(top = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Gemini is parsing transcript...", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    if (voiceTranscript.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Transcript: \"$voiceTranscript\"",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // --- 2. PHOTO / BADGE TAGGING SECTION ---
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Photo / Badge Tagging", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (photoUriString != null) {
                            Image(
                                painter = rememberAsyncImagePainter(photoUriString),
                                contentDescription = "Person Photo",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = Color.Gray
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = {
                            val uri = PhotoStorageHelper.createImageUri(context)
                            tempCameraUri = uri
                            cameraLauncher.launch(uri)
                        }) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Take Photo")
                        }

                        OutlinedButton(onClick = { galleryLauncher.launch("image/*") }) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Gallery")
                        }
                    }
                }
            }

            // --- 3. FORM FIELDS ---
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Person Name *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = designation,
                onValueChange = { designation = it },
                label = { Text("Role / Designation / Company") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("What are they doing / Short Description") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            OutlinedTextField(
                value = linkedinUrl,
                onValueChange = { linkedinUrl = it },
                label = { Text("LinkedIn Profile / Social Media URL") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = contactNumber,
                onValueChange = { contactNumber = it },
                label = { Text("Contact Number / WhatsApp") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    if (name.isBlank()) {
                        Toast.makeText(context, "Please enter at least a name.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val person = Person(
                        eventId = eventId,
                        name = name.trim(),
                        designation = designation.trim(),
                        linkedinUrl = linkedinUrl.trim(),
                        description = description.trim(),
                        contactNumber = contactNumber.trim(),
                        photoUri = photoUriString,
                        voiceTranscript = voiceTranscript.ifBlank { null }
                    )
                    EventLinkRepository.addPerson(person)
                    Toast.makeText(context, "Contact saved successfully!", Toast.LENGTH_SHORT).show()
                    onPersonAdded()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Save Contact", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
