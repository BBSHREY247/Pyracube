package com.pyracube.music.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import com.pyracube.music.data.MusicStorageManager
import com.pyracube.music.ui.theme.PyracubeAccent
import com.pyracube.music.ui.theme.PyracubeBackground
import com.pyracube.music.ui.theme.PyracubeSurface
import com.pyracube.music.ui.theme.PyracubeSurfaceVariant
import com.pyracube.music.ui.theme.PyracubeTextMuted
import com.pyracube.music.ui.theme.PyracubeTextPrimary
import com.pyracube.music.ui.theme.PyracubeTextSecondary

@Composable
fun StorageScreen(
    storageManager: MusicStorageManager,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onFolderChanged: () -> Unit = {}
) {

    BackHandler {
        onBack()
    }

    var selectedFolder by remember {
        mutableStateOf(storageManager.getMusicFolder())
    }

    val folderPicker =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocumentTree()
        ) { uri: Uri? ->

            if (uri != null) {
                try {
                    storageManager.takePersistablePermission(uri)
                    storageManager.saveMusicFolder(uri)
                    selectedFolder = uri
                    onFolderChanged()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

    val folderName = selectedFolder?.let { uri ->
        DocumentFile
            .fromTreeUri(
                androidx.compose.ui.platform.LocalContext.current,
                uri
            )
            ?.name
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PyracubeBackground)
            .padding(20.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = PyracubeTextPrimary
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Text(
                text = "Music Storage",
                color = PyracubeTextPrimary,
                style = MaterialTheme.typography.headlineMedium
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Choose the folder Pyracube uses for your music.",
            color = PyracubeTextSecondary,
            style = MaterialTheme.typography.bodyLarge
        )

        Spacer(modifier = Modifier.height(28.dp))

        if (selectedFolder != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(PyracubeSurface)
                    .padding(16.dp),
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
                        imageVector = Icons.Default.Folder,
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
                        text = "Music Folder",
                        color = PyracubeTextSecondary,
                        style = MaterialTheme.typography.labelMedium
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = folderName ?: "Selected folder",
                        color = PyracubeTextPrimary,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Connected",
                    tint = PyracubeAccent,
                    modifier = Modifier.size(20.dp)
                )
            }

        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(PyracubeSurface)
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No music folder selected",
                    color = PyracubeTextMuted,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { folderPicker.launch(null) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PyracubeAccent,
                contentColor = PyracubeBackground
            )
        ) {
            Text(
                text = if (selectedFolder != null) "Change Music Folder" else "Choose Music Folder",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
