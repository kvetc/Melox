package com.melox.player.data.library

import com.melox.player.model.LocalPlaylist
import com.melox.player.model.PlaylistTrackEntry
import java.util.Locale

const val FOLDER_PLAYLIST_ID_PREFIX = "folder:"

fun isFolderPlaylistId(id: String): Boolean = id.startsWith(FOLDER_PLAYLIST_ID_PREFIX)

internal fun buildFolderPlaylists(folders: List<FolderGroup>): List<LocalPlaylist> =
    folders.filter { it.tracks.isNotEmpty() }
        .sortedBy { it.displayPath.lowercase(Locale.ROOT) }
        .map { folder ->
        val id = FOLDER_PLAYLIST_ID_PREFIX + folder.key
        LocalPlaylist(
            id = id,
            name = folder.name ?: folder.displayPath.ifEmpty { "/" },
            createdAtEpochMillis = folder.tracks.minOf { it.dateAddedEpochSeconds } * 1_000L,
            updatedAtEpochMillis = folder.tracks.maxOf { it.dateModifiedEpochSeconds } * 1_000L,
            entries = folder.tracks.map { track ->
                PlaylistTrackEntry(
                    id = "$id:${track.contentUri}",
                    addedAtEpochMillis = track.dateAddedEpochSeconds * 1_000L,
                    trackSnapshot = track,
                )
            },
        )
    }
