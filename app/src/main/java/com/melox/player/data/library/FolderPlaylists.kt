package com.melox.player.data.library

import com.melox.player.model.LocalPlaylist
import com.melox.player.model.PlaylistTrackEntry
import java.util.Locale

const val FOLDER_PLAYLIST_ID_PREFIX = "folder:"

fun isFolderPlaylistId(id: String): Boolean = id.startsWith(FOLDER_PLAYLIST_ID_PREFIX)

internal fun topLevelMusicFolderPath(path: String?): String? {
    val normalized = normalizeMusicFolderPath(path, includesFileName = false) ?: return null
    val segments = normalized.split('/').filter(String::isNotEmpty)
    val storageSegments = when {
        normalized.startsWith("/storage/emulated/0/") ||
            normalized.startsWith("/storage/self/primary/") -> 3
        normalized.startsWith("/mnt/sdcard/") -> 2
        normalized.startsWith("/sdcard/") -> 1
        normalized.startsWith("/storage/") || normalized.startsWith("/mnt/") -> 2
        else -> 0
    }
    if (segments.size <= storageSegments) return normalized
    return "/" + segments.take(storageSegments + 1).joinToString("/")
}

internal fun buildTopLevelFolderGroups(folders: List<FolderGroup>): List<FolderGroup> =
    folders.groupBy { folder ->
        topLevelMusicFolderPath(folder.path)?.lowercase(Locale.ROOT) ?: "unknown:${folder.key}"
    }.map { (key, nestedFolders) ->
        val path = nestedFolders.firstNotNullOfOrNull { topLevelMusicFolderPath(it.path) }
        val displayPath = folderDisplayPath(path)
        FolderGroup(
            key = key,
            name = displayPath.substringAfterLast('/').takeIf(String::isNotEmpty),
            path = path,
            displayPath = displayPath,
            tracks = nestedFolders.flatMap(FolderGroup::tracks),
        )
    }.sortedBy { it.displayPath.lowercase(Locale.ROOT) }

internal fun buildFolderPlaylists(folders: List<FolderGroup>): List<LocalPlaylist> =
    buildTopLevelFolderGroups(folders).map { folder ->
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
