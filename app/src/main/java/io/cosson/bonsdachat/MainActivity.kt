package io.cosson.bonsdachat

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val viewModel: VouchersViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        // Library texts and date formats must be French whatever the phone language.
        applyOverrideConfiguration(Configuration().apply { setLocale(Locale.FRANCE) })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Android delivers the same intent again when it recreates the activity.
        if (savedInstanceState == null) receiveSharedPdf(intent)
        // The app is always light, so keep dark system bar icons when the phone is in dark mode.
        val lightBars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = lightBars, navigationBarStyle = lightBars)
        setContent {
            BonsTheme {
                BonsNavigation(viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receiveSharedPdf(intent)
    }

    private fun receiveSharedPdf(intent: Intent) {
        val reopened = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (intent.action == Intent.ACTION_SEND && !reopened) {
            viewModel.sharedPdf.value = intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        }
    }
}
