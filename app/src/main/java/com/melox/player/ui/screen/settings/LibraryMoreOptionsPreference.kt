package com.melox.player.ui.screen.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.melox.player.R
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference

@Composable
internal fun LibraryMoreOptionsPreference(
    folderPlaylistsEnabled: Boolean,
    onFolderPlaylistsEnabledChange: (Boolean) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    ArrowPreference(
        title = stringResource(R.string.settings_library_more_options),
        summary = stringResource(R.string.settings_library_more_options_summary),
        onClick = { expanded = !expanded },
    )
    if (expanded) {
        SwitchPreference(
            title = stringResource(R.string.settings_folder_playlists_title),
            summary = stringResource(R.string.settings_folder_playlists_summary),
            checked = folderPlaylistsEnabled,
            onCheckedChange = onFolderPlaylistsEnabledChange,
        )
    }
}
