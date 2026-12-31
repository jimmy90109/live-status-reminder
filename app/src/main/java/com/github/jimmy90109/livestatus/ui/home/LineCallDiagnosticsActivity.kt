package com.github.jimmy90109.livestatus.ui.home

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.jimmy90109.livestatus.ui.theme.LiveStatusTheme

class LineCallDiagnosticsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LiveStatusTheme {
                val safeDrawingInsets = WindowInsets.safeDrawing
                val padding = safeDrawingInsets.asPaddingValues()
                val topPadding = maxOf(padding.calculateTopPadding(), 20.dp)
                val bottomPadding = maxOf(padding.calculateBottomPadding(), 20.dp)
                Box(Modifier.fillMaxSize()) {
                    LineCallDiagnosticsPage(
                        topPadding = topPadding,
                        bottomPadding = bottomPadding,
                        onBack = { finish() },
                    )
                    StatusBarProtection(safeDrawingInsets)
                }
            }
        }
    }

    companion object {
        fun createIntent(context: Context): Intent =
            Intent(context, LineCallDiagnosticsActivity::class.java)
    }
}
