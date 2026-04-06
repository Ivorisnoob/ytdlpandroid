package com.example.ytdlpandroid

import android.os.Bundle
import android.os.Environment
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLException
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            YoutubeDL.getInstance().init(application)
            YoutubeDL.getInstance().updateYoutubeDL(application)
        } catch (e: YoutubeDLException) {
            Log.e("YTDL", "failed to initialize youtubedl-android", e)
        }

        setContent {
            MaterialTheme(
                colorScheme = dynamicLightColorScheme(this), // Assuming API 31+ for dynamic colors if available
                typography = Typography() // Use default Material 3 typography
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen(
                        onDownload = { url ->
                            downloadVideo(url)
                        }
                    )
                }
            }
        }
    }

    private fun downloadVideo(url: String) {
        if (url.isBlank()) {
            Toast.makeText(this, "Please enter a valid URL", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val youtubeDLDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "ytdlpandroid"
                )
                if (!youtubeDLDir.exists()) {
                    val created = youtubeDLDir.mkdirs()
                    if (!created) {
                        throw Exception("Failed to create download directory")
                    }
                }

                val request = YoutubeDLRequest(url)
                request.addOption("-o", youtubeDLDir.absolutePath + "/%(title)s.%(ext)s")
                request.addOption("--no-mtime")
                request.addOption("-f", "bestvideo[ext=mp4]+bestaudio[ext=m4a]/best[ext=mp4]/best")

                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "Download started...", Toast.LENGTH_SHORT).show()
                }

                YoutubeDL.getInstance().execute(request, "Task", { progress, etaInSeconds, _ ->
                    Log.d("YTDL", "Progress: $progress, ETA: $etaInSeconds")
                })

                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "Download Complete!", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Log.e("YTDL", "Download failed", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "Download Failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(onDownload: (String) -> Unit) {
    var url by remember { mutableStateOf("") }
    var isDownloading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Video Downloader",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Text(
            text = "Powered by yt-dlp",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(bottom = 48.dp)
        )

        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("Paste Video URL") },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            singleLine = true,
            colors = TextFieldDefaults.outlinedTextFieldColors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            )
        )

        Button(
            onClick = {
                isDownloading = true
                onDownload(url)
                // Simulate resetting state after a short delay for UI feedback
                // In a real app, this should be tied to the actual download state
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            enabled = url.isNotBlank()
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Download Icon",
                modifier = Modifier.padding(end = 8.dp)
            )
            Text(
                text = "Download",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
