package com.ember.music

import android.content.ContentUris
import android.content.Context
import android.media.audiofx.Equalizer
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

data class Song(
    val id: Long, val title: String, val artist: String, val album: String,
    val albumId: Long, val duration: Long, val uri: Uri, val dateAdded: Long
) {
    val artUri: Uri get() = ContentUris.withAppendedId(
        Uri.parse("content://media/external/audio/albumart"), albumId)
}

fun loadSongs(ctx: Context): List<Song> {
    val out = mutableListOf<Song>()
    val proj = arrayOf(
        MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.ALBUM_ID, MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.DATE_ADDED)
    ctx.contentResolver.query(
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, proj,
        "${MediaStore.Audio.Media.IS_MUSIC}=1 AND ${MediaStore.Audio.Media.DURATION}>5000",
        null, "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC")?.use { c ->
        while (c.moveToNext()) {
            val id = c.getLong(0)
            out += Song(id,
                c.getString(1) ?: "Unknown",
                (c.getString(2) ?: "Unknown Artist").removePrefix("<unknown>").ifBlank { "Unknown Artist" },
                c.getString(3) ?: "Unknown Album", c.getLong(4), c.getLong(5),
                ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id),
                c.getLong(6))
        }
    }
    return out
}

object Prefs {
    private fun sp(ctx: Context) = ctx.getSharedPreferences("ember", Context.MODE_PRIVATE)
    fun favorites(ctx: Context): MutableSet<Long> =
        (sp(ctx).getStringSet("favs", emptySet()) ?: emptySet()).mapNotNull { it.toLongOrNull() }.toMutableSet()
    fun saveFavorites(ctx: Context, favs: Set<Long>) =
        sp(ctx).edit().putStringSet("favs", favs.map { it.toString() }.toSet()).apply()
    fun playlists(ctx: Context): MutableMap<String, MutableList<Long>> {
        val raw = sp(ctx).getString("playlists", "") ?: ""
        val map = mutableMapOf<String, MutableList<Long>>()
        raw.split("\n").filter { it.contains("|") }.forEach { line ->
            val (name, ids) = line.split("|", limit = 2)
            map[name] = ids.split(",").mapNotNull { it.toLongOrNull() }.toMutableList()
        }
        return map
    }
    fun savePlaylists(ctx: Context, map: Map<String, List<Long>>) =
        sp(ctx).edit().putString("playlists",
            map.entries.joinToString("\n") { "${it.key}|${it.value.joinToString(",")}" }).apply()
    fun recent(ctx: Context): List<Long> =
        (sp(ctx).getString("recent", "") ?: "").split(",").mapNotNull { it.toLongOrNull() }
    fun addRecent(ctx: Context, id: Long) {
        val list = (listOf(id) + recent(ctx)).distinct().take(50)
        sp(ctx).edit().putString("recent", list.joinToString(",")).apply()
    }
}

object AppPlayer {
    var player: ExoPlayer? = null
    var current by mutableStateOf<Song?>(null)
    var isPlaying by mutableStateOf(false)
    var position by mutableStateOf(0L)
    var duration by mutableStateOf(0L)
    var shuffle by mutableStateOf(false)
    var repeatMode by mutableStateOf(Player.REPEAT_MODE_OFF)
    val queue = mutableStateListOf<Song>()
    var queueIndex by mutableStateOf(-1)
    var equalizer: Equalizer? = null

    fun ensure(ctx: Context): ExoPlayer {
        player?.let { return it }
        val p = ExoPlayer.Builder(ctx.applicationContext).build()
        p.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onMediaItemTransition(item: MediaItem?, reason: Int) {
                queueIndex = p.currentMediaItemIndex
                current = queue.getOrNull(queueIndex)
                current?.let { Prefs.addRecent(ctx, it.id) }
            }
            override fun onPlaybackStateChanged(state: Int) {
                duration = if (p.duration > 0) p.duration else 0L
            }
        })
        player = p
        return p
    }

    fun playQueue(ctx: Context, songs: List<Song>, start: Int) {
        if (songs.isEmpty()) return
        val p = ensure(ctx)
        queue.clear(); queue.addAll(songs)
        queueIndex = start.coerceIn(0, songs.lastIndex)
        p.setMediaItems(songs.map { s ->
            MediaItem.Builder().setUri(s.uri).setMediaId(s.id.toString())
                .setMediaMetadata(MediaMetadata.Builder()
                    .setTitle(s.title).setArtist(s.artist).setAlbumTitle(s.album)
                    .setArtworkUri(s.artUri).build()).build()
        }, queueIndex, 0L)
        p.prepare(); p.play()
        current = songs[queueIndex]; duration = current!!.duration
        Prefs.addRecent(ctx, current!!.id)
        try {
            equalizer?.release()
            equalizer = Equalizer(0, p.audioSessionId).apply { enabled = true }
        } catch (_: Exception) {}
    }

    fun toggle() { player?.let { if (it.isPlaying) it.pause() else it.play() } }
    fun next() { player?.seekToNextMediaItem() }
    fun prev() { player?.let { if (it.currentPosition > 3000) it.seekTo(0) else it.seekToPreviousMediaItem() } }
    fun seekTo(ms: Long) { player?.seekTo(ms); position = ms }
    fun toggleShuffle() { shuffle = !shuffle; player?.shuffleModeEnabled = shuffle }
    fun cycleRepeat() {
        repeatMode = when (repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        player?.repeatMode = repeatMode
    }
    fun jumpTo(index: Int) { player?.seekTo(index, 0L); player?.play() }
    fun refreshPosition() {
        player?.let {
            position = it.currentPosition.coerceAtLeast(0)
            if (it.duration > 0) duration = it.duration
            isPlaying = it.isPlaying
        }
    }
}

class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    override fun onCreate() {
        super.onCreate()
        session = MediaSession.Builder(this, AppPlayer.ensure(this)).build()
    }
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = session
    override fun onDestroy() { session?.release(); super.onDestroy() }
}

fun fmt(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}
