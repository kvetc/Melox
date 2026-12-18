package com.melox.player

import com.melox.player.data.library.FolderGroup
import com.melox.player.data.library.buildFolderPlaylists
import com.melox.player.data.library.isFolderPlaylistId
import com.melox.player.data.playlist.resolvePlaylistTracks
import com.melox.player.model.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderPlaylistsTest {
    @Test
    fun everyDirectoryContainingSongsBecomesAnAvailableVirtualPlaylist() {
        val groups = listOf(
            folder("/storage/emulated/0/Music/list1", 1L),
            folder("/storage/emulated/0/Music/list2/nested", 2L),
            folder("/storage/emulated/0/Podcasts", 3L),
        )
        val playlists = buildFolderPlaylists(groups)

        assertEquals(listOf("list1", "nested", "Podcasts"), playlists.map { it.name })
        assertFalse(playlists.any { it.name == "Music" })
        assertTrue(playlists.all { isFolderPlaylistId(it.id) })
        assertEquals(listOf(1L), playlists[0].entries.map { it.trackSnapshot.id })
        assertEquals(listOf(2L), playlists[1].entries.map { it.trackSnapshot.id })
        assertEquals(1_000L, playlists[0].updatedAtEpochMillis)
        assertFalse(AppSettings().folderPlaylistsEnabled)

        val libraryTracks = groups.flatMap(FolderGroup::tracks)
        val resolved = playlists.flatMap { resolvePlaylistTracks(it, libraryTracks, emptySet()) }
        assertEquals(3, resolved.size)
        assertTrue(resolved.all { it.available })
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
