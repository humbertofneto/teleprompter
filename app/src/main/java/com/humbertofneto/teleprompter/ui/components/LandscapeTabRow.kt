package com.humbertofneto.teleprompter.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LandscapeTabRow(
    selectedTab: Int,
    onTabChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .background(Color(0xFF2E2E2E)),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Home Tab
        Button(
            onClick = { onTabChange(0) },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (selectedTab == 0) Color(0xFF43A047) else Color.Transparent,
                contentColor = if (selectedTab == 0) Color.White else Color(0xFF9E9E9E)
            ),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentPadding = PaddingValues(0.dp)
        ) {
            Text(
                text = "Home",
                fontSize = 11.sp,
                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal
            )
        }

        // Library Tab
        Button(
            onClick = { onTabChange(1) },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (selectedTab == 1) Color(0xFF43A047) else Color.Transparent,
                contentColor = if (selectedTab == 1) Color.White else Color(0xFF9E9E9E)
            ),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentPadding = PaddingValues(0.dp)
        ) {
            Text(
                text = "Library",
                fontSize = 11.sp,
                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal
            )
        }

        // Gigs Tab
        Button(
            onClick = { onTabChange(2) },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (selectedTab == 2) Color(0xFF43A047) else Color.Transparent,
                contentColor = if (selectedTab == 2) Color.White else Color(0xFF9E9E9E)
            ),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentPadding = PaddingValues(0.dp)
        ) {
            Text(
                text = "Gigs",
                fontSize = 11.sp,
                fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}
