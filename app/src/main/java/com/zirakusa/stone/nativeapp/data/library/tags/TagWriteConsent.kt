package com.zirakusa.stone.nativeapp.data.library.tags

/**
 * Who confirms a tag edit before the file changes. Never nobody:
 * - a song from Android's media index (Android 11+): Android's own «¿Permitir que Stone Lite modifique…?» dialog
 *   (MediaStore.createWriteRequest), asked on every save;
 * - a song from a folder the person chose (or a private file): Stone Lite's «¿Cambiar el archivo?» question;
 * - a song from the media index on Android 8–10: not offered (it would need the broad storage permission).
 * Pure, so the rule is tested.
 */
object TagWriteConsent {
    enum class Route { SYSTEM_DIALOG, APP_DIALOG, UNAVAILABLE }

    fun route(fromMediaStore: Boolean, sdk: Int): Route = when {
        !fromMediaStore -> Route.APP_DIALOG
        sdk >= 30 -> Route.SYSTEM_DIALOG
        else -> Route.UNAVAILABLE
    }
}
