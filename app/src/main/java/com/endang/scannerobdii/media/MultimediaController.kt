package com.endang.scannerobdii.media

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import java.net.URLEncoder

class MultimediaController(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    var currentTrackUri: String? = null
        private set
    var currentTrackTitle: String = "Belum ada lagu dipilih"
        private set
    var isPlaying: Boolean = false
        private set

    fun playAudioUri(uriString: String, title: String): Boolean {
        return try {
            stopAudio()
            val mp = MediaPlayer().apply {
                setDataSource(context, Uri.parse(uriString))
                prepare()
                start()
                setOnCompletionListener {
                    this@MultimediaController.isPlaying = false
                }
            }
            mediaPlayer = mp
            currentTrackUri = uriString
            currentTrackTitle = title
            isPlaying = true
            true
        } catch (_: Exception) {
            isPlaying = false
            false
        }
    }

    fun togglePlayPause(): Boolean {
        val mp = mediaPlayer ?: return false
        return try {
            if (mp.isPlaying) {
                mp.pause()
                isPlaying = false
            } else {
                mp.start()
                isPlaying = true
            }
            isPlaying
        } catch (_: Exception) {
            false
        }
    }

    fun stopAudio() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {}
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
        isPlaying = false
    }

    fun buildYouTubeUrl(queryOrInput: String): String {
        val trimmed = queryOrInput.trim()
        if (trimmed.isEmpty()) return "https://m.youtube.com"
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed
        }
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        return "https://m.youtube.com/results?search_query=$encoded"
    }

    fun buildGoogleMapsUrl(destinationOrQuery: String): String {
        val trimmed = destinationOrQuery.trim()
        if (trimmed.isEmpty()) {
            return "https://maps.google.com/?q=Indonesia"
        }
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        return "https://maps.google.com/?q=$encoded"
    }

    fun handleSpecialScheme(rawUrl: String): Boolean {
        val lower = rawUrl.lowercase()
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return false
        }
        return try {
            if (lower.startsWith("intent://")) {
                val parsed = Intent.parseUri(rawUrl, Intent.URI_INTENT_SCHEME)
                val fallbackUrl = parsed.getStringExtra("browser_fallback_url")
                if (!fallbackUrl.isNullOrBlank()) {
                    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(webIntent)
                    return true
                }
                parsed.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(parsed)
                true
            } else {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }
        } catch (_: Exception) {
            true
        }
    }

    fun launchExternalMapsNavigation(destinationOrQuery: String): String {
        val trimmed = destinationOrQuery.trim()
        val navUri = if (trimmed.isEmpty()) {
            Uri.parse("https://maps.google.com/?q=Indonesia")
        } else {
            Uri.parse("google.navigation:q=${Uri.encode(trimmed)}")
        }
        val primaryIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(primaryIntent)
            "Membuka aplikasi navigasi untuk: ${if (trimmed.isEmpty()) "Peta" else trimmed}"
        } catch (_: Exception) {
            try {
                val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildGoogleMapsUrl(trimmed))).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallbackIntent)
                "Membuka Google Maps di browser untuk: ${if (trimmed.isEmpty()) "Peta" else trimmed}"
            } catch (_: Exception) {
                "Gagal membuka aplikasi Maps eksternal. Gunakan peta bawaan di bawah."
            }
        }
    }
}
