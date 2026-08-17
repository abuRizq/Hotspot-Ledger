package com.hotspotledger.app.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.hotspotledger.app.R

val TajawalFontFamily = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_regular, FontWeight.Medium),
    Font(R.font.tajawal_regular, FontWeight.SemiBold),
    Font(R.font.tajawal_regular, FontWeight.Bold),
    Font(R.font.tajawal_regular, FontWeight.ExtraBold),
)

/** Mirrors --sh-text-* scale (px values treated 1:1 as sp). */
object LedgerType {
    val xs = TextStyle(fontFamily = TajawalFontFamily, fontSize = 11.sp, lineHeight = 15.sp)
    val sm = TextStyle(fontFamily = TajawalFontFamily, fontSize = 13.sp, lineHeight = 19.sp)
    val base = TextStyle(fontFamily = TajawalFontFamily, fontSize = 15.sp, lineHeight = 24.sp)
    val md = TextStyle(fontFamily = TajawalFontFamily, fontSize = 17.sp, lineHeight = 25.sp)
    val lg = TextStyle(fontFamily = TajawalFontFamily, fontSize = 22.sp, lineHeight = 28.sp)
    val xl = TextStyle(fontFamily = TajawalFontFamily, fontSize = 28.sp, lineHeight = 33.sp)
    val xxl = TextStyle(fontFamily = TajawalFontFamily, fontSize = 36.sp, lineHeight = 39.sp)
    val xxxl = TextStyle(fontFamily = TajawalFontFamily, fontSize = 48.sp, lineHeight = 48.sp)
}
