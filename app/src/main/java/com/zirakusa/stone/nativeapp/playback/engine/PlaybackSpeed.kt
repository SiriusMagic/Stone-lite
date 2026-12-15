package com.zirakusa.stone.nativeapp.playback.engine

/** Velocidad guardada por la persona; se aplica al reproductor activo y al siguiente que se cree. */
object PlaybackSpeed {
    @Volatile var player: ExoStonePlayer? = null
    @Volatile private var value = 1f

    fun set(speed: Float) {
        value = speed.coerceIn(.5f, 2f)
        player?.setSpeed(value)
    }
}
