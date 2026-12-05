package com.pyracube.music.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.pyracube.music.data.SongEntity
import com.pyracube.music.ui.theme.PyracubeAccent
import com.pyracube.music.ui.theme.PyracubeBackground
import com.pyracube.music.ui.theme.PyracubeSurface
import com.pyracube.music.ui.theme.PyracubeSurfaceInput
import com.pyracube.music.ui.theme.PyracubeSurfaceVariant
import com.pyracube.music.ui.theme.PyracubeTextMuted
import com.pyracube.music.ui.theme.PyracubeTextPrimary
import com.pyracube.music.ui.theme.PyracubeTextSecondary
import java.io.File
import java.text.Normalizer
import java.util.Locale

@Composable
fun SearchScreen(
    songs: List<SongEntity>,
    query: String,
    onQueryChange: (String) -> Unit,
    onSongClick: (SongEntity, List<SongEntity>) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    val normalizedQuery = remember(query) {
        normalizeSearchText(query)
    }

    val tokens = remember(normalizedQuery) {
        normalizedQuery.split(' ').filter { it.isNotBlank() }
    }

    /*
     * Pre-compute the searchable text for every song once per library change,
     * so typing stays fast even with large libraries.
     */
    val searchIndex = remember(songs) {
        songs.associate { song -> song.id to song.searchableText() }
    }

    val filteredSongs = remember(songs, tokens, searchIndex) {
        if (tokens.isEmpty()) {
            songs
        } else {
            songs.filter { song ->
                val haystack = searchIndex[song.id].orEmpty()
                tokens.all { token -> haystack.contains(token) }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PyracubeBackground)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 20.dp)
        ) {
            Text(
                text = "Search",
                color = PyracubeTextPrimary,
                style = MaterialTheme.typography.headlineLarge
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Find any song in your library",
                color = PyracubeTextSecondary,
                style = MaterialTheme.typography.bodyLarge
            )

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        "Search songs, artists, albums",
                        color = PyracubeTextMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = PyracubeTextMuted
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                onQueryChange("")
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear search",
                                tint = PyracubeTextMuted
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Search
                ),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        keyboardController?.hide()
                    }
                ),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = PyracubeSurfaceVariant,
                    focusedBorderColor = PyracubeAccent,
                    unfocusedContainerColor = PyracubeSurfaceInput,
                    focusedContainerColor = PyracubeSurfaceInput,
                    cursorColor = PyracubeAccent,
                    focusedTextColor = PyracubeTextPrimary,
                    unfocusedTextColor = PyracubeTextPrimary
                )
            )

            Spacer(modifier = Modifier.height(20.dp))
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            when {
                songs.isEmpty() -> {
                    item {
                        EmptySearchState(
                            title = "No music found",
                            subtitle = "Add music to your library to start searching",
                            icon = Icons.Default.MusicNote
                        )
                    }
                }

                filteredSongs.isEmpty() -> {
                    item {
                        EmptySearchState(
                            title = "No results found",
                            subtitle = "Try searching with a different keyword",
                            icon = Icons.Default.Search
                        )
                    }
                }

                else -> {
                    item {
                        Text(
                            text = if (tokens.isEmpty()) {
                                "${filteredSongs.size} song${if (filteredSongs.size != 1) "s" else ""}"
                            } else {
                                "${filteredSongs.size} result${if (filteredSongs.size != 1) "s" else ""}"
                            },
                            color = PyracubeTextSecondary,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    items(
                        items = filteredSongs,
                        key = { it.id }
                    ) { song ->
                        SearchResultRow(
                            song = song,
                            onClick = {
                                keyboardController?.hide()
                                onSongClick(song, filteredSongs)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptySearchState(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = PyracubeTextMuted,
            modifier = Modifier.size(48.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = title,
            color = PyracubeTextPrimary,
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = subtitle,
            color = PyracubeTextMuted,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun SearchResultRow(
    song: SongEntity,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PyracubeSurface)
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (song.artworkUri != null) {
            AsyncImage(
                model = File(song.artworkUri),
                contentDescription = "${song.title} artwork",
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(PyracubeSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = PyracubeAccent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            Text(
                text = song.title,
                color = PyracubeTextPrimary,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1
            )

            Text(
                text = if (song.artist.isBlank()) song.album else song.artist,
                color = PyracubeTextSecondary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1
            )
        }
    }
}

/*
 * Normalize text so search ignores case, accents, punctuation and
 * extra whitespace. Keeps letters/digits from every language intact.
 */
private fun normalizeSearchText(value: String): String {
    val lower = value.lowercase(Locale.getDefault())
    val decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD)
    return decomposed
        .replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .trim()
        .replace(Regex("\\s+"), " ")
}

private fun SongEntity.searchableText(): String {
    val fileName = runCatching {
        Uri.decode(uri.substringAfterLast('/'))
    }.getOrDefault("")

    return normalizeSearchText(
        "$title $artist $album $fileName"
    )
}
