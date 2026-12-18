package com.melox.player

import com.melox.player.data.library.FolderGroup
import com.melox.player.data.library.buildFolderPlaylists
import com.melox.player.data.library.isFolderPlaylistId
import com.melox.player.data.library.topLevelMusicFolderPath
import com.melox.player.model.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderPlaylistsTest {
    @Test
    fun nestedSongsMergeIntoTheFirstDirectoryOnEachStorageVolume() {
        assertEquals("/storage/emulated/0/Music", topLevelMusicFolderPath("/storage/emulated/0/Music/A/B"))
        assertEquals("/storage/ABCD/Music", topLevelMusicFolderPath("/storage/ABCD/Music/A/B"))
        assertEquals("/sdcard/Music", topLevelMusicFolderPath("/sdcard/Music/A"))
        assertEquals("/storage/emulated/0", topLevelMusicFolderPath("/storage/emulated/0"))

        val groups = listOf(
            folder("/storage/emulated/0/Music/A", 1L),
            folder("/storage/emulated/0/Music/B/C", 2L),
            folder("/storage/emulated/0/Podcasts", 3L),
        )
        val playlists = buildFolderPlaylists(groups)
        assertEquals(listOf("Music", "Podcasts"), playlists.map { it.name })
        assertEquals(listOf(1L, 2L), playlists.first().entries.map { it.trackSnapshot.id })
        assertTrue(playlists.all { isFolderPlaylistId(it.id) })
        assertEquals(2_000L, playlists.first().updatedAtEpochMillis)
        assertFalse(AppSettings().folderPlaylistsEnabled)
    }

    private fun folder(path: String, id: Long): FolderGroup {
        val track = musicTrack(
            id = id,
            title = "Track $id",
            dateAddedEpochSeconds = id,
            fileName = "$id.mp3",
            fileSizeBytes = 1L,
            durationMs = 1L,
            dateModifiedEpochSeconds = id,
        ).copy(folderPath = path)
        return FolderGroup(
            key = path.lowercase(),
            name = path.substringAfterLast('/'),
            path = path,
            displayPath = path,
            tracks = listOf(track),
        )
    }
}
