package com.example.bsstimer.ui

import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import com.example.bsstimer.data.AppUpdateInfo
import com.example.bsstimer.data.AppUpdateRepository

@Composable
fun AppUpdateDialog(update: AppUpdateInfo, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update available: ${update.tag}") },
        text = {
            Text(
                text = update.notes.ifBlank { "A newer version of BSS Assistant is available." },
                maxLines = 12,
                overflow = TextOverflow.Ellipsis
            )
        },
        confirmButton = {
            TextButton(onClick = {
                try {
                    AppUpdateRepository.downloadUpdate(context, update)
                    Toast.makeText(context, "Download started. Tap the Android download notification to install the update.", Toast.LENGTH_LONG).show()
                    onDismiss()
                } catch (error: Exception) {
                    Toast.makeText(context, error.message ?: "Could not start the download.", Toast.LENGTH_LONG).show()
                }
            }) { Text("Download update") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Later") } }
    )
}
