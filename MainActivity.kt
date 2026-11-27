package com.xeus.music

import android.Manifest
import android.content.pm.PackageManager
import android.database.Cursor
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer

data class AudioTrack(val title: String, val artist: String, val uri: android.net.Uri)

class MainActivity : ComponentActivity() {
    private var player: ExoPlayer? = null
    private lateinit var list: LinearLayout
    private val tracks = mutableListOf<AudioTrack>()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) loadTracks() else showMessage("Audio permission is needed to scan your music.")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this).build()

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 24)
            setBackgroundColor(android.graphics.Color.rgb(8, 8, 16))
        }
        val title = TextView(this).apply {
            text = "XEUS MUSIC"
            textSize = 28f
            setTextColor(android.graphics.Color.rgb(190, 130, 255))
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "Beyond the Sound. Beyond the Ordinary."
            textSize = 13f
            setTextColor(android.graphics.Color.LTGRAY)
            gravity = Gravity.CENTER
        }
        val refresh = Button(this).apply {
            text = "SCAN MY MUSIC"
            setOnClickListener { requestAudioPermission() }
        }
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        page.addView(title)
        page.addView(subtitle)
        page.addView(refresh)
        page.addView(list)
        setContentView(page)
        requestAudioPermission()
    }

    private fun requestAudioPermission() {
        val permission = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            loadTracks()
        } else {
            permissionLauncher.launch(permission)
        }
    }

    private fun loadTracks() {
        tracks.clear()
        list.removeAllViews()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sort = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        val cursor: Cursor? = contentResolver.query(collection, projection, selection, null, sort)
        cursor?.use {
            val idCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            while (it.moveToNext()) {
                val id = it.getLong(idCol)
                val name = it.getString(titleCol) ?: "Unknown track"
                val artist = it.getString(artistCol) ?: "Unknown artist"
                val uri = android.content.ContentUris.withAppendedId(collection, id)
                tracks.add(AudioTrack(name, artist, uri))
            }
        }
        if (tracks.isEmpty()) {
            showMessage("No music found. Add audio files to your device and scan again.")
        } else {
            tracks.forEachIndexed { index, track ->
                val button = Button(this).apply {
                    text = "${track.title}\n${track.artist}"
                    isAllCaps = false
                    setOnClickListener { playTrack(index) }
                }
                list.addView(button)
            }
        }
    }

    private fun playTrack(index: Int) {
        val track = tracks.getOrNull(index) ?: return
        player?.apply {
            setMediaItem(MediaItem.fromUri(track.uri))
            prepare()
            play()
        }
        showMessage("Playing: ${track.title}")
    }

    private fun showMessage(message: String) {
        val label = TextView(this).apply {
            text = message
            textSize = 14f
            setTextColor(android.graphics.Color.WHITE)
            setPadding(8, 12, 8, 12)
        }
        list.addView(label, 0)
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }
}
