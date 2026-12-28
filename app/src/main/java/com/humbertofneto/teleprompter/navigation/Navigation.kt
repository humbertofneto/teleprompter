package com.humbertofneto.teleprompter.navigation

sealed class Screen(val route: String) {
    object Library : Screen("library")
    object Player : Screen("player/{songId}") {
        fun createRoute(songId: Int) = "player/$songId"
    }
    object EditSong : Screen("edit/{songId}") {
        fun createRoute(songId: Int) = "edit/$songId"
    }
}
