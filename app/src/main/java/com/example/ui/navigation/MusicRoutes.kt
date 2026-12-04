package com.example.ui.navigation

import kotlinx.serialization.Serializable

sealed interface MusicRoute {
    @Serializable
    data object Main : MusicRoute

    @Serializable
    data class PlaylistDetail(val playlistId: String) : MusicRoute

    @Serializable
    data object Favorites : MusicRoute

    @Serializable
    data object Settings : MusicRoute
}
