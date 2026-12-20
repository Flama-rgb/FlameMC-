package com.flamemc.app

import android.os.Bundle
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
private val Raised = Color(0xFF383838)
private val MainText = Color(0xFFF4F4F4)
private val Muted = Color(0xFFAAAAAA)
private val Accent = Color(0xFF10A37F)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FlameMcApp() }
    }
}

@Composable
private fun FlameMcApp() {
    var page by remember { mutableStateOf("Create") }
    var prompt by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("Text to video") }
    var duration by remember { mutableStateOf("30 sec") }
    var ratio by remember { mutableStateOf("16:9") }
    var camera by remember { mutableStateOf("Slow dolly") }
    var style by remember { mutableStateOf("Cinematic") }
    var notice by remember { mutableStateOf("") }
    var projectName by remember { mutableStateOf("My first film") }
    var script by remember { mutableStateOf("") }
    var elementName by remember { mutableStateOf("") }
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("flamemc_settings", Context.MODE_PRIVATE) }
    var backendUrl by remember { mutableStateOf(preferences.getString("backend_url", "https://flamemc-api-j0r3.onrender.com") ?: "https://flamemc-api-j0r3.onrender.com") }
    var backendToken by remember { mutableStateOf("") }
    var generatedVideoUrl by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }
    var openAiEnabled by remember { mutableStateOf(preferences.getBoolean("openai_enabled", false)) }
    var localModelPath by remember { mutableStateOf(preferences.getString("local_model_path", "") ?: "") }
    var localVaePath by remember { mutableStateOf(preferences.getString("local_vae_path", "") ?: "") }
    var localT5Path by remember { mutableStateOf(preferences.getString("local_t5_path", "") ?: "") }
    var localEngineReady by remember { mutableStateOf(false) }
    var localEngineBusy by remember { mutableStateOf(false) }
    var localEngineNotice by remember { mutableStateOf("Choose the three model files to set up offline video generation.") }
    var modelPickerTarget by remember { mutableStateOf("model") }
    var generatedLocalFile by remember { mutableStateOf<File?>(null) }
    val scope = rememberCoroutineScope()
    val modelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                localEngineNotice = "Copying model file into FlameMC storage..."
                runCatching { withContext(Dispatchers.IO) { copyModelFile(context, uri, modelPickerTarget) } }
                    .onSuccess { file ->
                        when (modelPickerTarget) {
                            "model" -> { localModelPath = file.absolutePath; preferences.edit().putString("local_model_path", localModelPath).apply() }
                            "vae" -> { localVaePath = file.absolutePath; preferences.edit().putString("local_vae_path", localVaePath).apply() }
                            else -> { localT5Path = file.absolutePath; preferences.edit().putString("local_t5_path", localT5Path).apply() }
                        }
                        localEngineReady = false
                        localEngineNotice = "File added: " + file.name
                    }
                    .onFailure { localEngineNotice = "Could not copy model file: " + (it.message ?: "unknown error") }
            }
        }
    }

    var libraryVideos by remember { mutableStateOf(emptyList<File>()) }
    LaunchedEffect(page) {
        if (page == "Video Library") {
            while (true) {
                libraryVideos = savedVideos(context)
                delay(2000)
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(background = AppBg, surface = Surface, primary = Accent, onBackground = MainText, onSurface = MainText)) {
        Column(Modifier.fillMaxSize().background(AppBg)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).background(Raised, RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) { Text("🔥", fontSize = 19.sp) }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("FlameMC", color = MainText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("AI VIDEO STUDIO", color = Muted, fontSize = 9.sp, letterSpacing = 1.4.sp)
                }
                Spacer(Modifier.weight(1f))
                Text("Preview", color = Muted, fontSize = 11.sp, modifier = Modifier.background(Surface, CircleShape).padding(horizontal = 11.dp, vertical = 7.dp))
            }
            HorizontalDivider(color = Color(0xFF3A3A3A))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(17.dp)) {
                when (page) {
                    "More" -> {
                        PageHeading("More tools", "Extra tools for your video projects.")
                        listOf("Video Library", "Script", "Elements", "Audio", "Retake", "Export", "Connection", "Local Engine").forEach { tool ->
                            Row(Modifier.fillMaxWidth().background(Surface, RoundedCornerShape(14.dp)).clickable { page = tool }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(tool, color = MainText, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                Text("Open  ›", color = Accent, fontSize = 12.sp)
                            }
                        }
                    }

                    "Video Library" -> {
                        PageHeading("My Videos", "Saved on this phone · available offline")
                        val totalBytes = libraryVideos.sumOf { it.length() }
                        Text("${libraryVideos.size} videos · ${formatBytes(totalBytes)} used", color = Muted, fontSize = 12.sp)
                        if (libraryVideos.isEmpty()) {
                            EmptyPanel("No saved videos yet", "Generate a video, then tap Download MP4. It will be stored on this phone.")
                        } else {
                            libraryVideos.forEach { video ->
                                Panel {
                                    Text(video.name, color = MainText, fontWeight = FontWeight.Medium)
                                    Text(formatBytes(video.length()), color = Muted, fontSize = 11.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { openSavedVideo(context, video) }, colors = ButtonDefaults.buttonColors(containerColor = Accent), modifier = Modifier.weight(1f)) { Text("▶ Play") }
                                        OutlinedButton(onClick = { if (video.delete()) libraryVideos = savedVideos(context) }, modifier = Modifier.weight(1f)) { Text("Delete") }
                                    }
                                }
                            }
                        }
                        Text("Videos are stored in FlameMC's app folder on your phone. Clearing app data or uninstalling FlameMC may remove them.", color = Muted, fontSize = 11.sp)
                    }
                    "Local Engine" -> {
                        PageHeading("On-device video engine", "Generate short clips on this phone. No cloud API key is needed.")
                        Panel {
                            Text("Model files", color = MainText, fontWeight = FontWeight.SemiBold)
                            Text("Main video model · " + if (localModelPath.isBlank()) "Not selected" else File(localModelPath).name, color = Muted, fontSize = 11.sp)
                            OutlinedButton(onClick = { modelPickerTarget = "model"; modelPicker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) { Text("Choose main model file") }
                            Text("VAE companion · " + if (localVaePath.isBlank()) "Not selected" else File(localVaePath).name, color = Muted, fontSize = 11.sp)
                            OutlinedButton(onClick = { modelPickerTarget = "vae"; modelPicker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) { Text("Choose VAE file") }
                            Text("T5 text encoder · " + if (localT5Path.isBlank()) "Not selected" else File(localT5Path).name, color = Muted, fontSize = 11.sp)
                            OutlinedButton(onClick = { modelPickerTarget = "t5"; modelPicker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) { Text("Choose T5 file") }
                            Button(
                                enabled = !localEngineBusy && localModelPath.isNotBlank() && localVaePath.isNotBlank() && localT5Path.isNotBlank(),
                                onClick = {
                                    scope.launch {
                                        localEngineBusy = true
                                        localEngineReady = false
                                        localEngineNotice = "Loading video model into memory. This can take a while..."
                                        try {
                                            val ready = withContext(Dispatchers.IO) { LocalVideoEngine.initialize(localModelPath, localVaePath, localT5Path) }
                                            localEngineReady = ready
                                            localEngineNotice = if (ready) "Local video engine ready. Try a short text-to-video generation." else "Model loaded, but it does not report video-generation support."
                                        } catch (error: Exception) {
                                            localEngineNotice = "Could not load model: " + (error.message ?: "model or device not supported")
                                        } finally {
                                            localEngineBusy = false
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Accent)
                            ) { Text(if (localEngineBusy) "Loading engine..." else "Load local video engine") }
                            Text(localEngineNotice, color = if (localEngineReady) Accent else Muted, fontSize = 12.sp)
                        }
                        Text("This local integration currently exports one short 16-frame clip (about 2 seconds at 8 fps). The model files are large, and 4 GB RAM may not be enough to load them reliably.", color = Color(0xFFFFC36B), fontSize = 12.sp)
                    }
                    "Connection" -> {
                        PageHeading("Connections", "Connect FlameMC to your backend and optional AI services.")
                        Panel {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("ChatGPT / OpenAI assistant", color = MainText, fontWeight = FontWeight.Medium)
                                    Text(if (openAiEnabled) "Enabled · AI script requests are allowed" else "Disabled · no AI script requests will be sent", color = Muted, fontSize = 11.sp)
                                }
                                Switch(checked = openAiEnabled, onCheckedChange = {
                                    openAiEnabled = it
                                    preferences.edit().putBoolean("openai_enabled", it).apply()
                                    notice = if (it) "OpenAI assistant enabled. A backend API key is still required." else "OpenAI assistant disabled in this app."
                                })
                            }
                            Text("Backend URL", color = MainText, fontWeight = FontWeight.Medium)
                            OutlinedTextField(backendUrl, { backendUrl = it.trimEnd('/'); preferences.edit().putString("backend_url", backendUrl).apply() }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("https://your-server.example.com") }, singleLine = true)
                            Text("Backend access token", color = MainText, fontWeight = FontWeight.Medium)
                            OutlinedTextField(backendToken, { backendToken = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Server token") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                            Text("This is only the FlameMC server token. OpenAI and video-provider keys stay on the backend server, never in the app.", color = Muted, fontSize = 11.sp)
                            Button(onClick = {
                                scope.launch {
                                    notice = "Checking server..."
                                    val result = runCatching { apiRequest(backendUrl, null, "GET", "/health") }
                                    notice = result.fold(
                                        { "Server reachable · video: " + (if (it.optBoolean("generationConfigured")) "configured" else "not configured") + " · OpenAI scriptwriter: " + (if (it.optBoolean("scriptAssistantConfigured")) "connected" else "not configured") },
                                        { "Connection failed: " + (it.message ?: "Check the URL.") }
                                    )
                                }
                            }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Text("Test server connection") }
                            if (notice.isNotBlank()) Text(notice, color = Muted, fontSize = 12.sp)
                        }
                    }
                    "Create" -> {
                        PageHeading("Create a video", "Start with a prompt, image or script.")
                        Panel {
                            Text("Describe your video", color = MainText, fontWeight = FontWeight.Medium)
                            OutlinedTextField(prompt, { prompt = it; notice = "" }, modifier = Modifier.fillMaxWidth().heightIn(min = 115.dp), placeholder = { Text("A cinematic scene of...") }, minLines = 4,
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = MainText, unfocusedTextColor = MainText, focusedBorderColor = Accent, unfocusedBorderColor = Muted, cursorColor = Accent))
                            Text("Generation", color = Muted, fontSize = 12.sp)
                            ChoiceRow(listOf("Text to video", "Image to video", "Audio to video"), mode) { mode = it }
                            Text("Duration", color = Muted, fontSize = 12.sp)
                            ChoiceRow(listOf("6 sec", "8 sec", "10 sec", "15 sec", "30 sec", "1 min", "2 min", "3 min"), duration) { duration = it }
                            val requestedSeconds = durationSeconds(duration)
                            Text("Estimated phone storage: about " + formatBytes((requestedSeconds * 1024L * 1024L).toLong()) + ". Actual size depends on quality and compression.", color = Muted, fontSize = 11.sp)
                            if (requestedSeconds > 10) {
                                Text("Long videos are generated as multiple short scenes and stitched into one MP4. This needs a configured video provider and FFmpeg on the backend.", color = Color(0xFFFFC36B), fontSize = 11.sp)
                            }
                            Text("Aspect ratio", color = Muted, fontSize = 12.sp)
                            ChoiceRow(listOf("16:9", "9:16"), ratio) { ratio = it }
                            Text("Visual style", color = Muted, fontSize = 12.sp)
                            ChoiceRow(listOf("Cinematic", "Anime", "Realistic", "Animation"), style) { style = it }
                            Text("Camera movement", color = Muted, fontSize = 12.sp)
                            ChoiceRow(listOf("Static", "Slow dolly", "Pan", "Tilt", "Crane", "Handheld"), camera) { camera = it }

                            Button(
                                enabled = !isGenerating,
                                onClick = {
                                    if (prompt.isBlank()) {
                                        notice = "Write a prompt first."
                                    } else if (mode != "Text to video") {
                                        notice = "This connected version currently supports Text to video only."
                                    } else if (localEngineReady) {
                                        scope.launch {
                                            isGenerating = true
                                            generatedVideoUrl = ""
                                            generatedLocalFile = null
                                            notice = "Generating locally on your phone. Keep FlameMC open..."
                                            try {
                                                val output = File(context.getExternalFilesDir(android.os.Environment.DIRECTORY_MOVIES), "FlameMC/FlameMC-local-" + System.currentTimeMillis() + ".mp4")
                                                val result = withContext(Dispatchers.IO) {
                                                    LocalVideoEngine.generateMp4(prompt.trim() + ". Visual style: " + style + ". Camera movement: " + camera + ".", output)
                                                }
                                                generatedLocalFile = result
                                                notice = "Local video created and saved on your phone."
                                            } catch (error: Exception) {
                                                notice = "Local generation failed: " + (error.message ?: "try a compatible model")
                                            } finally {
                                                isGenerating = false
                                            }
                                        }
                                    } else if (backendUrl.isBlank() || backendToken.isBlank()) {
                                        notice = "Open More → Connection and enter your deployed backend URL and server token."
                                    } else {
                                        scope.launch {
                                            isGenerating = true
                                            generatedVideoUrl = ""
                                            notice = "Submitting your video..."
                                            try {
                                                val longFilm = durationSeconds(duration) > 10
                                                val endpoint = if (longFilm) "/api/films" else "/api/generations"
                                                val submitted = apiRequest(
                                                    backendUrl, backendToken, "POST", endpoint,
                                                    JSONObject()
                                                        .put("prompt", prompt.trim() + ". Visual style: " + style + ". Camera movement: " + camera + ".")
                                                        .put("mode", "text-to-video")
                                                        .put("durationSeconds", durationSeconds(duration))
                                                        .put("aspectRatio", ratio)
                                                )
                                                val jobId = submitted.getString("id")
                                                var finished = false
                                                repeat(if (longFilm) 3600 else 120) { attempt ->
                                                    if (!finished) {
                                                        delay(3000)
                                                        val statusPath = if (longFilm) "/api/films/" + jobId else "/api/generations/" + jobId
                                                        val status = apiRequest(backendUrl, backendToken, "GET", statusPath)
                                                        when (status.optString("status").lowercase()) {
                                                            "completed" -> {
                                                                generatedVideoUrl = if (longFilm) backendUrl.trimEnd('/') + "/api/films/" + jobId + "/video" else status.getString("videoUrl")
                                                                notice = if (longFilm) "Your film is ready! Scenes stitched together." else "Your video is ready!"
                                                                finished = true
                                                            }
                                                            "failed" -> throw IllegalStateException(status.optString("error", "Video generation failed."))
                                                            else -> notice = if (longFilm) "Generating scene " + status.optInt("progress") + "/" + status.optInt("totalClips") + " · " + status.optString("status") else "Generating your video... " + (attempt + 1) + "/120"
                                                        }
                                                    }
                                                }
                                                if (!finished) notice = "Still processing. Check again shortly."
                                            } catch (error: Exception) {
                                                notice = error.message ?: "Could not generate the video."
                                            } finally {
                                                isGenerating = false
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Accent),
                                shape = RoundedCornerShape(13.dp)
                            ) { Text(if (isGenerating) "Generating..." else "✦  Generate video", fontWeight = FontWeight.SemiBold) }
                            if (notice.isNotBlank()) Text(notice, color = Muted, fontSize = 12.sp)
                            if (generatedVideoUrl.isNotBlank() || generatedLocalFile != null) {
                                Button(onClick = {
                                    if (generatedLocalFile != null) {
                                        runCatching { openSavedVideo(context, generatedLocalFile!!) }
                                            .onFailure { notice = "Could not open the saved video." }
                                    } else if (generatedVideoUrl.contains("/api/films/")) {
                                        notice = "Tap Download MP4 to save your finished film, then play it from My Videos."
                                    } else {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(generatedVideoUrl))) }
                                            .onFailure { notice = "Could not open the video link." }
                                    }
                                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Raised)) { Text("▶  Preview video") }
                                Button(onClick = {
                                    if (generatedLocalFile != null) notice = "Already saved in More → Video Library."
                                    else downloadVideo(context, generatedVideoUrl, backendToken)
                                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Text(if (generatedLocalFile != null) "✓  Saved on phone" else "↓  Download MP4") }
                            }

                        }
                        PageHeading("Recent generations", "Your generated shots will appear here.")
                        EmptyPanel("No generations yet", "Create your first shot to start building a film.")
                    }
                    "Projects" -> {
                        PageHeading("Projects", "Keep every scene and asset in one workspace.")
                        Panel {
                            Text("New project", color = MainText, fontWeight = FontWeight.SemiBold)
                            OutlinedTextField(projectName, { projectName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Project name") })
                            Button(onClick = { notice = if (projectName.isBlank()) "Enter a project name." else "Project workspace created locally for this preview." }, colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Text("Create project") }
                            if (notice.isNotBlank()) Text(notice, color = Muted, fontSize = 12.sp)
                        }
                        ProjectTile(projectName, "Gen Space · Storyboard · Timeline")
                    }
                    "Script" -> {
                        PageHeading("AI Scriptwriter", if (openAiEnabled) "Turn an idea into a scene-by-scene script with OpenAI." else "Switch on the OpenAI assistant in More → Connection to use AI scriptwriting.")
                        Panel {
                            OutlinedTextField(script, { script = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp), label = { Text("Your story idea or script") }, placeholder = { Text("A young explorer discovers a hidden city...") }, minLines = 6)
                            Button(
                                enabled = !isGenerating && openAiEnabled,
                                onClick = {
                                    if (!openAiEnabled) {
                                        notice = "Turn on the ChatGPT / OpenAI assistant in More → Connection first."
                                    } else if (script.isBlank()) {
                                        notice = "Add a story idea first."
                                    } else if (backendUrl.isBlank() || backendToken.isBlank()) {
                                        notice = "Connect your FlameMC backend in More → Connection first."
                                    } else {
                                        scope.launch {
                                            isGenerating = true
                                            notice = "Writing your scenes with AI..."
                                            try {
                                                val result = apiRequest(
                                                    backendUrl, backendToken, "POST", "/api/script",
                                                    JSONObject()
                                                        .put("idea", script.trim())
                                                        .put("durationSeconds", durationSeconds(duration))
                                                )
                                                script = result.getString("script")
                                                notice = "AI script and scene breakdown ready."
                                            } catch (error: Exception) {
                                                notice = error.message ?: "Could not create the script."
                                            } finally {
                                                isGenerating = false
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Accent)
                            ) { Text(if (isGenerating) "Writing..." else "✦  Break into scenes") }
                            if (notice.isNotBlank()) Text(notice, color = Muted, fontSize = 12.sp)
                        }
                        FeatureTile("Scene breakdown", "OpenAI turns your idea into timed scenes and shots.")
                        FeatureTile("Shot list", "Includes framing, camera movement, action and dialogue.")
                    }
                    "Storyboard" -> {
                        PageHeading("Storyboard", "Plan your film one shot at a time.")
                        FeatureTile("Scene 01 · Establishing shot", "Wide view · Location · Lighting")
                        FeatureTile("Scene 02 · Main action", "Medium shot · Character action")
                        FeatureTile("Scene 03 · Closing shot", "Close-up · Final moment")
                        Button(onClick = { notice = "Storyboard frame editor is planned; generated images will populate each shot." }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Text("＋  Add storyboard frame") }
                        if (notice.isNotBlank()) Text(notice, color = Muted, fontSize = 12.sp)
                    }
                    "Timeline" -> {
                        PageHeading("Timeline editor", "Arrange shots, adjust pacing and layer sound.")
                        FeatureTile("VIDEO TRACK 1", "＋ Add clips · Drag to reorder · Trim edges")
                        FeatureTile("AUDIO TRACK 1", "＋ Add voiceover, music or sound effects")
                        FeatureTile("TRANSITIONS", "Cut · Fade · Dissolve")
                        Button(onClick = { notice = "Timeline editing controls are a prototype; clip processing is not connected yet." }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Text("Open timeline") }
                        if (notice.isNotBlank()) Text(notice, color = Muted, fontSize = 12.sp)
                    }
                    "Elements" -> {
                        PageHeading("Elements library", "Reuse characters, objects and locations across shots.")
                        Panel {
                            OutlinedTextField(elementName, { elementName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Element name") }, placeholder = { Text("e.g. Main character") })
                            ChoiceRow(listOf("Character", "Object", "Location"), style) { style = it }
                            Button(onClick = { notice = if (elementName.isBlank()) "Name your element first." else "Element draft saved in this preview." }, colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Text("＋  Add element") }
                            if (notice.isNotBlank()) Text(notice, color = Muted, fontSize = 12.sp)
                        }
                        FeatureTile("@ Elements", "Reference saved characters and places in your prompts.")
                    }
                    "Audio" -> {
                        PageHeading("Audio studio", "Build the sound layer for your video.")
                        FeatureTile("Voiceover & dialogue", "Add narration or character dialogue.")
                        FeatureTile("Music", "Choose a soundtrack and set its level.")
                        FeatureTile("Sound effects", "Layer atmosphere and action sounds.")
                        FeatureTile("Audio-to-video", "Use an audio reference to guide a performance.")
                        Text("Audio upload, generation and mixing need audio-service integration.", color = Muted, fontSize = 12.sp)
                    }
                    "Retake" -> {
                        PageHeading("Retake & revisions", "Improve one shot without rebuilding the whole project.")
                        Panel {
                            OutlinedTextField(prompt, { prompt = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Describe the change") }, placeholder = { Text("Change the lighting to sunset...") }, minLines = 3)
                            ChoiceRow(listOf("Lighting", "Camera", "Background", "Action"), camera) { camera = it }
                            Button(onClick = { notice = "Shot retakes require a generated source clip and connected AI provider." }, colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Text("Revise selected shot") }
                            if (notice.isNotBlank()) Text(notice, color = Muted, fontSize = 12.sp)
                        }
                    }
                    "Export" -> {
                        PageHeading("Export", "Prepare your finished video for sharing.")
                        FeatureTile("Video export", "MP4 · Choose resolution and aspect ratio.")
                        FeatureTile("Storyboard export", "Animated storyboard or PDF pitch deck.")
                        FeatureTile("Social formats", "Landscape, portrait and square versions.")
                        Button(onClick = { notice = "Export becomes available after video generation and timeline rendering are connected." }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent)) { Text("Export project") }
                        if (notice.isNotBlank()) Text(notice, color = Muted, fontSize = 12.sp)
                    }
                }
                Text("FlameMC · Creative studio preview", color = Muted, fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
            NavigationBar(containerColor = Color(0xFF292929), contentColor = MainText) {
                listOf("Create", "Projects", "Storyboard", "Timeline", "More").forEach { item ->
                    NavigationBarItem(selected = page == item || (item == "More" && page in listOf("Video Library", "Script", "Elements", "Audio", "Retake", "Export", "Connection", "Local Engine")),
                        onClick = { page = item }, icon = { Text(when(item) { "Create" -> "✦"; "Projects" -> "▦"; "Storyboard" -> "▤"; "Timeline" -> "▥"; else -> "•••" }) },
                        label = { Text(item, fontSize = 9.sp) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Accent, selectedTextColor = Accent, indicatorColor = Color(0xFF17483D), unselectedIconColor = Muted, unselectedTextColor = Muted))
                }
            }
        }
    }
}

@Composable
private fun PageHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, color = MainText, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = Muted, fontSize = 13.sp)
    }
}

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(Surface, RoundedCornerShape(19.dp)).border(1.dp, Color(0xFF444444), RoundedCornerShape(19.dp)).padding(15.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
private fun ChoiceRow(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { option ->
            val active = selected == option
            Box(Modifier.weight(1f).background(if (active) Color(0xFF17483D) else Raised, RoundedCornerShape(10.dp))
                .border(1.dp, if (active) Accent else Color.Transparent, RoundedCornerShape(10.dp))
                .clickable { onSelect(option) }.padding(horizontal = 7.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                Text(option, color = if (active) Color(0xFFB8F0DF) else MainText, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun FeatureTile(title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth().background(Surface, RoundedCornerShape(15.dp)).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).background(Raised, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) { Text("✦", color = Accent) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = MainText, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ProjectTile(title: String, subtitle: String) {
    FeatureTile(title, subtitle)
}


private suspend fun apiRequest(baseUrl: String, token: String?, method: String, path: String, body: JSONObject? = null): JSONObject =
    withContext(Dispatchers.IO) {
        val connection = (URL(baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 20000
            readTimeout = 30000
            setRequestProperty("Accept", "application/json")
            if (!token.isNullOrBlank()) setRequestProperty("Authorization", "Bearer " + token)
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = if (response.isBlank()) JSONObject() else JSONObject(response)
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException(json.optString("error", "Server error " + connection.responseCode))
            }
            json
        } finally {
            connection.disconnect()
        }
    }

private fun downloadVideo(context: Context, videoUrl: String, token: String? = null) {
    val fileName = "FlameMC-" + System.currentTimeMillis() + ".mp4"
    File(context.getExternalFilesDir(android.os.Environment.DIRECTORY_MOVIES), "FlameMC").mkdirs()
    val request = DownloadManager.Request(Uri.parse(videoUrl))
        .setTitle(fileName)
        .setDescription("Saving to your phone's FlameMC video library")
        .setMimeType("video/mp4")
        .apply { if (!token.isNullOrBlank() && videoUrl.contains("/api/films/")) addRequestHeader("Authorization", "Bearer " + token) }
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setDestinationInExternalFilesDir(context, android.os.Environment.DIRECTORY_MOVIES, "FlameMC/$fileName")
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    manager.enqueue(request)
}

private fun durationSeconds(label: String): Int = when (label) {
    "1 min" -> 60
    "2 min" -> 120
    "3 min" -> 180
    else -> label.removeSuffix(" sec").toIntOrNull() ?: 8
}

private fun savedVideos(context: Context): List<File> {
    val folder = File(context.getExternalFilesDir(android.os.Environment.DIRECTORY_MOVIES), "FlameMC")
    return folder.listFiles()?.filter { it.isFile && it.extension.equals("mp4", true) }?.sortedByDescending { it.lastModified() } ?: emptyList()
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024L -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    else -> String.format("%.0f KB", bytes / 1024.0)
}

private fun openSavedVideo(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
    val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "video/mp4").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(intent)
}

@Composable
private fun EmptyPanel(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().background(Surface, RoundedCornerShape(17.dp)).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text("▧", color = Muted, fontSize = 28.sp)
        Text(title, color = MainText, fontWeight = FontWeight.Medium)
        Text(subtitle, color = Muted, fontSize = 11.sp)
    }
}
