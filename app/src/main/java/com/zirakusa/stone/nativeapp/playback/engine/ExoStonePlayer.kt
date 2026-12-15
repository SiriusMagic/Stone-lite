package com.zirakusa.stone.nativeapp.playback.engine

import android.annotation.SuppressLint
import android.content.Context
import android.view.Surface
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer

/**
 * [StonePlayer] sobre ExoPlayer (Media3). Reproduce los formatos normales que Android decodifica
 * (MP3, AAC/M4A, FLAC, Ogg, WAV, MP4, MKV…) directamente desde el archivo original, sin convertir nada.
 * Todo se llama desde el hilo principal, como exige ExoPlayer.
 */
class ExoStonePlayer(context: Context) : StonePlayer {
    private val exo = ExoPlayer.Builder(context.applicationContext).build()
    private val items = ArrayList<StoneMedia>()
    /** Índice de la canción actual, llevado por Stone: ExoPlayer lo actualiza un poco después de cada cambio. */
    private var index = 0
    private val listeners = ArrayList<StonePlayer.Listener>()
    private var audioFocus = true

    init {
        exo.setAudioAttributes(AUDIO_ATTRIBUTES, audioFocus)
        exo.addListener(Bridge())
        PlaybackSpeed.player = this
    }

    /** Velocidad de reproducción, sin cambiar el tono. */
    fun setSpeed(value: Float) {
        exo.playbackParameters = PlaybackParameters(value.coerceIn(.5f, 2f))
    }

    /** Ids de la sesión de audio: el ecualizador y el refuerzo de Android se enganchan aquí. */
    // ExoPlayer marca esta propiedad como @UnstableApi, pero es estable y el ecualizador la necesita.
    val audioSessionId: Int
        @SuppressLint("UnsafeOptInUsageError") get() = exo.audioSessionId

    override val mediaItemCount: Int get() = items.size
    override fun getMediaItemAt(index: Int): StoneMedia = items[index]
    override val currentMediaItem: StoneMedia? get() = items.getOrNull(index)
    override val currentMediaItemIndex: Int get() = index
    override val playbackState: Int get() = exo.playbackState
    override val playWhenReady: Boolean get() = exo.playWhenReady
    override val isPlaying: Boolean get() = exo.isPlaying
    override val currentPosition: Long get() = exo.currentPosition
    override val duration: Long get() = exo.duration
    override var repeatMode: Int
        get() = exo.repeatMode
        set(value) { exo.repeatMode = value }
    override var volume: Float
        get() = exo.volume
        set(value) { exo.volume = value }
    override val videoSize: VideoSize
        get() = exo.videoSize.let { VideoSize(it.width, it.height) }
    override val playerError: String? get() = exo.playerError?.message
    override var handleAudioFocus: Boolean
        get() = audioFocus
        set(value) {
            audioFocus = value
            exo.setAudioAttributes(AUDIO_ATTRIBUTES, value)
        }

    override fun setMediaItems(items: List<StoneMedia>, startIndex: Int, startPositionMs: Long) {
        this.items.clear()
        this.items += items
        index = startIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
        exo.setMediaItems(items.map(::toMediaItem), startIndex, startPositionMs)
        announceCurrent(StonePlayer.TRANSITION_PLAYLIST)
    }

    override fun addMediaItems(index: Int, items: List<StoneMedia>) {
        this.items.addAll(index, items)
        if (index <= this.index) this.index += items.size
        exo.addMediaItems(index, items.map(::toMediaItem))
    }

    override fun moveMediaItem(from: Int, to: Int) {
        items.add(to, items.removeAt(from))
        index = when {
            index == from -> to
            from < index && index <= to -> index - 1
            to <= index && index < from -> index + 1
            else -> index
        }
        exo.moveMediaItem(from, to)
    }

    override fun removeMediaItem(index: Int) {
        items.removeAt(index)
        if (index < this.index) this.index--
        this.index = this.index.coerceAtMost((items.size - 1).coerceAtLeast(0))
        exo.removeMediaItem(index)
    }

    override fun replaceMediaItem(index: Int, item: StoneMedia) {
        items[index] = item
        exo.replaceMediaItem(index, toMediaItem(item))
    }

    override fun clearMediaItems() {
        items.clear()
        index = 0
        exo.clearMediaItems()
    }

    override fun prepare() = exo.prepare()
    override fun play() = exo.play()
    override fun pause() = exo.pause()
    override fun seekTo(positionMs: Long) = exo.seekTo(positionMs)
    override fun seekToDefaultPosition(index: Int) {
        this.index = index
        exo.seekToDefaultPosition(index)
        announceCurrent(StonePlayer.TRANSITION_SEEK)
    }

    /**
     * ExoPlayer avisa de los cambios con un pequeño retraso. Stone avisa ya, con la canción que quedó elegida,
     * para que la lista y la portada no muestren la canción anterior un instante. El aviso de ExoPlayer llega
     * después con el mismo dato.
     */
    private fun announceCurrent(reason: Int) {
        val media = items.getOrNull(index)
        listeners.toList().forEach { it.onMediaItemTransition(media, reason) }
        val events = StonePlayer.Events(StonePlayer.EVENT_MEDIA_ITEM_TRANSITION)
        listeners.toList().forEach { it.onEvents(this, events) }
    }
    override fun seekToNext() = exo.seekToNext()
    override fun seekToPrevious() = exo.seekToPrevious()
    override fun hasNextMediaItem(): Boolean = exo.hasNextMediaItem()
    override fun stop() = exo.stop()
    override fun release() {
        if (PlaybackSpeed.player === this) PlaybackSpeed.player = null
        listeners.clear()
        exo.release()
    }

    override fun setVideoSurface(surface: Surface?) = exo.setVideoSurface(surface)

    override fun addListener(listener: StonePlayer.Listener) { listeners += listener }
    override fun removeListener(listener: StonePlayer.Listener) { listeners -= listener }

    private fun toMediaItem(media: StoneMedia): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(media.title)
            .setArtist(media.artist)
            .setAlbumTitle(media.album)
        media.artworkData?.let { metadata.setArtworkData(it, MediaMetadata.PICTURE_TYPE_FRONT_COVER) }
        return MediaItem.Builder()
            .setMediaId(media.mediaId)
            .setUri(media.uri)
            .setMediaMetadata(metadata.build())
            .build()
    }

    /** Traduce los avisos de ExoPlayer a los de Stone. */
    private inner class Bridge : Player.Listener {
        private var flags = 0

        override fun onEvents(player: Player, events: Player.Events) {
            flags = 0
            if (events.contains(Player.EVENT_IS_PLAYING_CHANGED)) flags = flags or StonePlayer.EVENT_IS_PLAYING_CHANGED
            if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) flags = flags or StonePlayer.EVENT_MEDIA_ITEM_TRANSITION
            if (events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED)) flags = flags or StonePlayer.EVENT_PLAYBACK_STATE_CHANGED
            if (events.contains(Player.EVENT_TIMELINE_CHANGED)) flags = flags or StonePlayer.EVENT_TIMELINE_CHANGED
            if (events.contains(Player.EVENT_VIDEO_SIZE_CHANGED)) flags = flags or StonePlayer.EVENT_VIDEO_SIZE_CHANGED
            if (events.contains(Player.EVENT_POSITION_DISCONTINUITY)) flags = flags or StonePlayer.EVENT_POSITION_DISCONTINUITY
            if (events.contains(Player.EVENT_REPEAT_MODE_CHANGED)) flags = flags or StonePlayer.EVENT_REPEAT_MODE_CHANGED
            if (events.contains(Player.EVENT_PLAYER_ERROR)) flags = flags or StonePlayer.EVENT_PLAYER_ERROR
            // Va al final, como en la interfaz: después de los avisos concretos.
            listeners.toList().forEach { it.onEvents(this@ExoStonePlayer, StonePlayer.Events(flags)) }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) =
            listeners.toList().forEach { it.onIsPlayingChanged(isPlaying) }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            // Se busca por id: en este aviso el índice de ExoPlayer puede aún ser el de la lista anterior.
            val found = mediaItem?.mediaId?.let { id -> items.indexOfFirst { it.mediaId == id } } ?: -1
            if (found >= 0) index = found
            val media = items.getOrNull(index)
            val stoneReason = when (reason) {
                Player.MEDIA_ITEM_TRANSITION_REASON_SEEK -> StonePlayer.TRANSITION_SEEK
                Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED -> StonePlayer.TRANSITION_PLAYLIST
                else -> StonePlayer.TRANSITION_AUTO
            }
            listeners.toList().forEach { it.onMediaItemTransition(media, stoneReason) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) =
            listeners.toList().forEach { it.onPlaybackStateChanged(playbackState) }

        override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
            val size = VideoSize(videoSize.width, videoSize.height)
            listeners.toList().forEach { it.onVideoSizeChanged(size) }
        }

        override fun onPlayerError(error: PlaybackException) {
            val message = error.message ?: error.errorCodeName
            listeners.toList().forEach { it.onPlayerError(message) }
        }
    }

    private companion object {
        val AUDIO_ATTRIBUTES: AudioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
    }
}
