package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberGreen
import com.example.ui.theme.CyberRed
import com.example.ui.theme.CyberYellow

data class GameItem(
    val id: String,
    val name: String,
    val genre: String = "Action",
    val playCount: Int = 0,
    val rating: Float = 4.8f,
    val accentColorHex: String = "#00E5FF",
    val simulatedProcessId: Int = (2000..9999).random()
) {
    val accentColor: Color
        get() = when (accentColorHex) {
            "#FF2E55" -> CyberRed
            "#00E5FF" -> CyberCyan
            "#00E676" -> CyberGreen
            "#FFFFD6" -> CyberYellow
            else -> Color(android.graphics.Color.parseColor(accentColorHex))
        }
}
