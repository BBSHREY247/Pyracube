package com.pyracube.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.pyracube.music.data.MusicStorageManager
import com.pyracube.music.data.PlaybackPreferences
import com.pyracube.music.ui.theme.PyracubeAccent
import com.pyracube.music.ui.theme.PyracubeBackground
import com.pyracube.music.ui.theme.PyracubeDivider
import com.pyracube.music.ui.theme.PyracubeSurface
import com.pyracube.music.ui.theme.PyracubeSurfaceVariant
import com.pyracube.music.ui.theme.PyracubeTextMuted
import com.pyracube.music.ui.theme.PyracubeTextPrimary
import com.pyracube.music.ui.theme.PyracubeTextSecondary

@Composable
fun MoreScreen(
    storageManager: MusicStorageManager,
    playbackPreferences: PlaybackPreferences,
    onMusicStorageClick: () -> Unit,
    onQueueClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PyracubeBackground)
            .padding(20.dp),
        verticalArrangement = Arrangement.Top
    ) {

        Text(
            text = "Settings",
            color = PyracubeTextPrimary,
            style = MaterialTheme.typography.headlineLarge
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Configure your experience",
            color = PyracubeTextSecondary,
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "General",
            color = PyracubeTextMuted,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        MoreOption(
            icon = Icons.Default.Folder,
            title = "Music Storage",
            subtitle =
                if (storageManager.hasMusicFolder()) {
                    "Folder selected"
                } else {
                    "Choose where your music is stored"
                },
            onClick = onMusicStorageClick
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Playback",
            color = PyracubeTextMuted,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        MoreOption(
            icon = Icons.Default.Settings,
            title = "Playback Queue",
            subtitle = "Reorder songs in current queue",
            onClick = onQueueClick
        )

        Spacer(modifier = Modifier.height(16.dp))

        var delaySeconds by remember {
            mutableFloatStateOf(playbackPreferences.getDelayMs() / 1000f)
        }
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Text(text = "Delay between songs: ${delaySeconds.toInt()}s", color = PyracubeTextPrimary)
            Slider(
                value = delaySeconds,
                onValueChange = { delaySeconds = it },
                onValueChangeFinished = {
                    playbackPreferences.setDelayMs((delaySeconds * 1000).toLong())
                },
                valueRange = 0f..10f
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        HorizontalDivider(
            color = PyracubeDivider,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        MoreOption(
            icon = Icons.Default.Info,
            title = "About Pyracube",
            subtitle = "Version 1.0",
            onClick = {}
        )
    }
}

@Composable
private fun MoreOption(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(PyracubeSurface)
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(PyracubeSurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PyracubeAccent,
                modifier = Modifier.size(22.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 14.dp)
        ) {

            Text(
                text = title,
                color = PyracubeTextPrimary,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = subtitle,
                color = PyracubeTextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = PyracubeTextMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}
