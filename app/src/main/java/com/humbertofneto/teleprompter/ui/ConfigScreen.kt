package com.humbertofneto.teleprompter.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ConfigScreen() {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val appHeaderPadding = if (isLandscape) 8.dp else 16.dp
    val appHeaderSize = if (isLandscape) 20.sp else 28.sp
    val contentPadding = if (isLandscape) 8.dp else 16.dp
    val titleSize = if (isLandscape) 18.sp else 24.sp
    val sectionTitleSize = if (isLandscape) 16.sp else 18.sp
    val textSize = if (isLandscape) 12.sp else 14.sp
    val valueSize = if (isLandscape) 14.sp else 16.sp
    val labelSize = if (isLandscape) 11.sp else 12.sp
    val spacerLarge = if (isLandscape) 12.dp else 24.dp
    val spacerMedium = if (isLandscape) 8.dp else 16.dp
    val spacerSmall = if (isLandscape) 6.dp else 12.dp
    val cardPadding = if (isLandscape) 12.dp else 16.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
    ) {
        // App Header - smaller in landscape
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1E1E1E))
                .padding(appHeaderPadding),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "GigScroll",
                fontSize = appHeaderSize,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF43A047)
            )
        }

        // Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
        ) {
            Text(
                text = "Settings",
                fontSize = titleSize,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(spacerLarge))

            // Theme section (placeholder)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xE61E1E1E)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(modifier = Modifier.padding(cardPadding)) {
                    Text(
                        text = "Theme",
                        fontSize = sectionTitleSize,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(if (isLandscape) 4.dp else 8.dp))
                    Text(
                        text = "Dark (Coming soon: Light, System)",
                        fontSize = textSize,
                        color = Color(0xFF9E9E9E)
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacerMedium))

            // About section
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xE61E1E1E)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column(modifier = Modifier.padding(cardPadding)) {
                    Text(
                        text = "About",
                        fontSize = sectionTitleSize,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(spacerSmall))

                    Text(
                        text = "Version",
                        fontSize = labelSize,
                        color = Color(0xFF9E9E9E)
                    )
                    Text(
                        text = "1.0.0",
                        fontSize = valueSize,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.height(spacerSmall))

                    Text(
                        text = "Developer",
                        fontSize = labelSize,
                        color = Color(0xFF9E9E9E)
                    )
                    Text(
                        text = "Tesouro",
                        fontSize = valueSize,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF43A047)
                    )
                }
            }
        }
    }
}
