package com.flamemc.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF090914)
private val Panel = Color(0xFF17172A)
private val Orange = Color(0xFFFF6A24)
private val Purple = Color(0xFF9B5CFF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FlameScreen() }
    }
}

@Composable
fun FlameScreen() {
    var prompt by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("Text to video") }
    var duration by remember { mutableStateOf("10 seconds") }
    var message by remember { mutableStateOf("Your next idea starts here.") }

    MaterialTheme(colorScheme = darkColorScheme(background = Night, surface = Panel, primary = Orange)) {
        Column(
            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF17102B), Night, Color(0xFF090914))))
                .verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🔥", fontSize = 30.sp)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("FLAME", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                    Text("MC  •  AI VIDEO STUDIO", color = Purple, fontSize = 10.sp, letterSpacing = 2.sp)
                }
                Spacer(Modifier.weight(1f))
                Text("BETA", color = Orange, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.border(1.dp, Orange, RoundedCornerShape(20.dp)).padding(horizontal = 12.dp, vertical = 6.dp))
            }
            Column(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xFF35165A), Color(0xFF63251E))), RoundedCornerShape(22.dp)).padding(20.dp)) {
                Text("MAKE YOUR NEXT\nBIG SCENE.", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black, lineHeight = 32.sp)
                Spacer(Modifier.height(8.dp))
                Text("Turn your imagination into cinematic videos.", color = Color(0xFFE3D8F7), fontSize = 13.sp)
            }
            Text("CREATE VIDEO", color = Color.White, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Describe your video", color = Color.White, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(value = prompt, onValueChange = { prompt = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                    placeholder = { Text("A futuristic city at sunset, cinematic camera movement...") }, minLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Purple, unfocusedBorderColor = Color(0xFF45455C)))
                Text("GENERATION MODE", color = Color.LightGray, fontSize = 10.sp, letterSpacing = 1.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Text to video", "Image to video").forEach { option ->
                        FilterChip(selected = mode == option, onClick = { mode = option }, label = { Text(option, fontSize = 11.sp) })
                    }
                }
                Text("VIDEO LENGTH", color = Color.LightGray, fontSize = 10.sp, letterSpacing = 1.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("5 seconds", "10 seconds", "20 seconds").forEach { option ->
                        FilterChip(selected = duration == option, onClick = { duration = option }, label = { Text(option, fontSize = 10.sp) })
                    }
                }
                Button(onClick = { message = if (prompt.isBlank()) "Add a video description first." else "Project settings saved. Connect an AI video service to generate clips." },
                    modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = Orange), shape = RoundedCornerShape(14.dp)) {
                    Text("✦  GENERATE VIDEO", fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                }
                Text(message, color = Color(0xFFC8B8E5), fontSize = 11.sp)
            }
            Text("YOUR PROJECTS", color = Color.White, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Box(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("▧", color = Purple, fontSize = 32.sp)
                    Text("No videos yet", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Your generated videos will appear here.", color = Color.LightGray, fontSize = 11.sp)
                }
            }
            Text("FlameMC • Early preview", color = Color.Gray, fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}
