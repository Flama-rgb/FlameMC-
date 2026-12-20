package com.flamemc.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AppBg = Color(0xFF212121)
private val Surface = Color(0xFF2F2F2F)
private val SurfaceRaised = Color(0xFF383838)
private val TextMain = Color(0xFFF4F4F4)
private val TextMuted = Color(0xFFAAAAAA)
private val Accent = Color(0xFF10A37F)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FlameMcApp() }
    }
}

@Composable
private fun FlameMcApp() {
    var prompt by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("Text to video") }
    var duration by remember { mutableStateOf("10 sec") }
    var quality by remember { mutableStateOf("Highest available") }
    var notice by remember { mutableStateOf("") }

    MaterialTheme(colorScheme = darkColorScheme(
        background = AppBg, surface = Surface, primary = Accent,
        onBackground = TextMain, onSurface = TextMain
    )) {
        Column(
            modifier = Modifier.fillMaxSize().background(AppBg)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // Simple, quiet app header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(38.dp).background(SurfaceRaised, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) { Text("🔥", fontSize = 20.sp) }
                Spacer(Modifier.width(11.dp))
                Column {
                    Text("FlameMC", color = TextMain, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    Text("AI VIDEO STUDIO", color = TextMuted, fontSize = 9.sp, letterSpacing = 1.6.sp)
                }
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier.background(Surface, CircleShape).padding(horizontal = 12.dp, vertical = 7.dp)
                ) { Text("Preview", color = TextMuted, fontSize = 11.sp) }
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Create a video", color = TextMain, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                Text("Bring an idea to life with AI.", color = TextMuted, fontSize = 14.sp)
            }

            // Prompt composer
            Column(
                modifier = Modifier.fillMaxWidth()
                    .background(Surface, RoundedCornerShape(22.dp))
                    .border(1.dp, Color(0xFF454545), RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it; notice = "" },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 142.dp),
                    placeholder = { Text("Describe the video you want to create...", color = TextMuted) },
                    minLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextMain,
                        unfocusedTextColor = TextMain,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = Accent
                    )
                )
                HorizontalDivider(color = Color(0xFF484848))
                Text("Creation settings", color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Text("Generation mode", color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModeChip("Text to video", mode == "Text to video") { mode = "Text to video" }
                    ModeChip("Image to video", mode == "Image to video") { mode = "Image to video" }
                }
                Text("Duration", color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("5 sec", "10 sec", "20 sec").forEach {
                        ModeChip(it, duration == it) { duration = it }
                    }
                }
                Text("Quality", color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                ModeChip(quality, true) { quality = "Highest available" }
                Button(
                    onClick = {
                        notice = if (prompt.isBlank()) "Add a description to get started."
                        else "Your settings are ready. Connect a video-generation service to create this clip."
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.White)
                ) {
                    Text("✦   Generate video", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                if (notice.isNotBlank()) Text(notice, color = TextMuted, fontSize = 12.sp)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Your creations", color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Text("See all", color = Accent, fontSize = 12.sp)
            }
            Column(
                modifier = Modifier.fillMaxWidth().background(Surface, RoundedCornerShape(18.dp)).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(Modifier.size(44.dp).background(SurfaceRaised, CircleShape), contentAlignment = Alignment.Center) {
                    Text("▧", color = TextMuted, fontSize = 21.sp)
                }
                Text("No videos yet", color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text("Your generated videos will show up here.", color = TextMuted, fontSize = 12.sp)
            }
            Text("FlameMC · Made for creative ideas", color = TextMuted, fontSize = 10.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(if (selected) Color(0xFF17483D) else SurfaceRaised, RoundedCornerShape(11.dp))
            .border(1.dp, if (selected) Accent else Color.Transparent, RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (selected) Color(0xFFB8F0DF) else TextMain, fontSize = 11.sp)
    }
}
