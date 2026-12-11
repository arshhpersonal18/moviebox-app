package com.arshhispro.moviebox

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.arshhispro.moviebox.ui.MovieboxApp
import com.arshhispro.moviebox.ui.MovieboxTheme

class MainActivity : ComponentActivity() {
    private var deepLinkTarget by mutableStateOf<Pair<String, Int>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        hideSystemStatusBar()
        deepLinkTarget = parseDeepLink(intent?.data)
        setContent {
            MovieboxTheme {
                MovieboxApp(
                    deepLink = deepLinkTarget,
                    onDeepLinkConsumed = { deepLinkTarget = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkTarget = parseDeepLink(intent.data)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemStatusBar()
    }

    private fun parseDeepLink(uri: Uri?): Pair<String, Int>? {
        if (uri == null || uri.scheme != "moviebox" || uri.host != "title") return null
        val segs = uri.pathSegments
        return when {
            segs.size >= 2 -> {
                val type = if (segs[0] == "tv") "tv" else "movie"
                val id = segs[1].toIntOrNull() ?: return null
                type to id
            }
            segs.size == 1 -> {
                val id = segs[0].toIntOrNull() ?: return null
                "movie" to id
            }
            else -> null
        }
    }

    private fun hideSystemStatusBar() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
    }
}
