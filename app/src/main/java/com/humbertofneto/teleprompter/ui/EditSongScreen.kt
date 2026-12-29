package com.humbertofneto.teleprompter.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.humbertofneto.teleprompter.viewmodel.LibraryViewModel
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun EditSongScreen(
    songId: Int,
    onBackClick: () -> Unit,
    viewModel: LibraryViewModel
) {
    var chordProContent by remember { mutableStateOf("") }
    var originalContent by remember { mutableStateOf("") }
    var songTitle by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var hasUnsavedChanges by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    // Responsive sizes
    val topBarPadding = if (isLandscape) 4.dp else 8.dp
    val topBarFontSize = if (isLandscape) 14.sp else 16.sp
    val contentPadding = if (isLandscape) 12.dp else 16.dp
    val buttonFontSize = if (isLandscape) 12.sp else 14.sp
    val textFieldFontSize = if (isLandscape) 12.sp else 14.sp

    // Load song
    LaunchedEffect(songId) {
        val song = viewModel.getSongById(songId)
        if (song != null) {
            chordProContent = song.chordProContent
            originalContent = song.chordProContent
            songTitle = song.title
        }
        isLoading = false
    }

    // Track changes
    LaunchedEffect(chordProContent) {
        hasUnsavedChanges = chordProContent != originalContent
    }

    // Handle back with unsaved changes
    fun handleBack() {
        if (hasUnsavedChanges) {
            showDiscardDialog = true
        } else {
            onBackClick()
        }
    }

    // Save function
    fun save() {
        scope.launch {
            isSaving = true
            errorMessage = null
            try {
                viewModel.updateSongContent(songId, chordProContent)
                originalContent = chordProContent
                hasUnsavedChanges = false
                android.util.Log.d("EDIT_SONG", "✅ Song saved successfully")
                // Show success briefly then go back
                kotlinx.coroutines.delay(500.milliseconds)
                onBackClick()
            } catch (e: Exception) {
                errorMessage = "Error: ${e.message}"
                android.util.Log.e("EDIT_SONG", "❌ Save failed: ${e.message}")
            } finally {
                isSaving = false
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar with back and save buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E1E1E))
                    .padding(topBarPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Back button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val backCircleSize = if (isLandscape) 32.dp else 40.dp
                    val backIconSize = if (isLandscape) 18.dp else 22.dp

                    Box(
                        modifier = Modifier
                            .size(backCircleSize)
                            .clip(CircleShape)
                            .background(Color(0xFF43A047))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { handleBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(backIconSize)
                        )
                    }

                    Text(
                        text = "Edit Song",
                        fontSize = topBarFontSize,
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Save button
                Button(
                    onClick = { save() },
                    enabled = hasUnsavedChanges && !isSaving && !isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF43A047),
                        disabledContainerColor = Color(0xFF2A2A2A)
                    ),
                    modifier = Modifier.height(if (isLandscape) 36.dp else 40.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "Save",
                            fontSize = buttonFontSize
                        )
                    }
                }
            }

            // Content area
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFF43A047))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(contentPadding)
                ) {
                    // Song title display
                    Text(
                        text = songTitle,
                        fontSize = if (isLandscape) 16.sp else 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // Helper text
                    Text(
                        text = "Edit the ChordPro content below. Changes are validated when you save.",
                        fontSize = if (isLandscape) 11.sp else 12.sp,
                        color = Color(0xFF9E9E9E),
                        modifier = Modifier.padding(bottom = if (isLandscape) 8.dp else 12.dp)
                    )

                    // Error message
                    if (errorMessage != null) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0x33E53935)
                            )
                        ) {
                            Text(
                                text = errorMessage!!,
                                fontSize = if (isLandscape) 11.sp else 12.sp,
                                color = Color(0xFFE53935),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // ChordPro text editor
                    OutlinedTextField(
                        value = chordProContent,
                        onValueChange = { chordProContent = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 400.dp)
                            .weight(1f, fill = false),
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = textFieldFontSize,
                            color = Color.White
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFF1E1E1E),
                            unfocusedContainerColor = Color(0xFF1E1E1E),
                            disabledContainerColor = Color(0xFF1E1E1E),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color(0xFF43A047),
                            focusedBorderColor = Color(0xFF43A047),
                            unfocusedBorderColor = Color(0xFF616161)
                        ),
                        placeholder = {
                            Text(
                                text = "ChordPro content...",
                                color = Color(0xFF616161),
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    )

                    // Extra space to ensure content is visible above keyboard
                    Spacer(modifier = Modifier.height(300.dp))
                }
            }
        }

        // Discard changes dialog
        if (showDiscardDialog) {
            AlertDialog(
                onDismissRequest = { showDiscardDialog = false },
                containerColor = Color(0xE61E1E1E),
                shape = RoundedCornerShape(16.dp),
                title = {
                    Text(
                        "Discard Changes?",
                        fontSize = if (isLandscape) 16.sp else 18.sp,
                        color = Color.White
                    )
                },
                text = {
                    Text(
                        "You have unsaved changes. Are you sure you want to discard them?",
                        fontSize = if (isLandscape) 12.sp else 14.sp,
                        color = Color.White
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showDiscardDialog = false
                            onBackClick()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE57373)
                        )
                    ) {
                        Text("Discard", fontSize = buttonFontSize)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showDiscardDialog = false }
                    ) {
                        Text("Cancel", fontSize = buttonFontSize, color = Color(0xFF9E9E9E))
                    }
                }
            )
        }
    }
}
