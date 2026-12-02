package com.vyora.editor.engine.media

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.vyora.editor.data.model.TrackType
import com.vyora.editor.data.model.VyoraProject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MediaPlaybackEngine(context: Context) {

    val player: ExoPlayer = ExoPlayer.Builder(context).build()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private var lastPlaylistSignature: String = ""

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
            }
        })
    }

    fun syncProject(project: VyoraProject) {
        val videoClips = project.tracks
            .filter { it.isVisible && (it.type == TrackType.MAIN_VIDEO || it.type == TrackType.IMAGE) }
            .flatMap { it.clips }
            .filter { !it.mediaUri.isNullOrBlank() }
            .sortedBy { it.startTimeMs }

        val signature = videoClips.joinToString("|") {
            "${it.id}:${it.mediaUri}:${it.trimStartMs}:${it.trimEndMs}:${it.speed}"
        }
        if (signature == lastPlaylistSignature) return
        lastPlaylistSignature = signature

        if (videoClips.isEmpty()) {
            player.clearMediaItems()
            return
        }

        val items = videoClips.map { clip ->
            val clipping = MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(clip.trimStartMs)
                .setEndPositionMs(clip.trimEndMs)
                .build()
            MediaItem.Builder()
                .setUri(Uri.parse(clip.mediaUri))
                .setClippingConfiguration(clipping)
                .build()
        }

        val currentSpeed = videoClips.firstOrNull()?.speed ?: 1f
        player.setMediaItems(items, true)
        player.playbackParameters = PlaybackParameters(currentSpeed.coerceIn(0.25f, 4f))
        player.prepare()
    }

    fun togglePlayPause() {
        if (player.isPlaying) player.pause() else player.play()
    }

    fun pause() {
        player.pause()
    }

    fun seekTo(positionMs: Long) {
        if (player.mediaItemCount > 0) {
            player.seekTo(positionMs.coerceAtLeast(0L))
        }
    }

    fun currentPositionMs(): Long = player.currentPosition.coerceAtLeast(0L)

    fun release() {
        player.release()
    }
}
