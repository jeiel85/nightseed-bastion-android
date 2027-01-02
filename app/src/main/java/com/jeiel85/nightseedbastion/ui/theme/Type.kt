package com.jeiel85.nightseedbastion.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.sp
import com.jeiel85.nightseedbastion.R

/** Song Myung for names and numbers that matter, Pretendard for everything that is read. Both are under the SIL Open Font License. */
val Title = FontFamily(Font(R.font.title))
val Body = FontFamily(Font(R.font.text, FontWeight.Normal), Font(R.font.text_bold, FontWeight.Bold))

/** Korean is broken between words, not inside them (Android 13 and later). */
private val Words = LineBreak.Paragraph.copy(wordBreak = LineBreak.WordBreak.Phrase)

val Typography = Typography(
    displayLarge = TextStyle(fontFamily = Title, fontSize = 54.sp, lineHeight = 58.sp, lineBreak = Words),
    displaySmall = TextStyle(fontFamily = Title, fontSize = 34.sp, lineHeight = 42.sp, lineBreak = Words),
    titleLarge = TextStyle(fontFamily = Title, fontSize = 24.sp, lineHeight = 31.sp, lineBreak = Words),
    titleMedium = TextStyle(fontFamily = Title, fontSize = 19.sp, lineHeight = 25.sp, lineBreak = Words),
    bodyLarge = TextStyle(fontFamily = Body, fontSize = 16.sp, lineHeight = 24.sp, lineBreak = Words),
    bodyMedium = TextStyle(fontFamily = Body, fontSize = 14.sp, lineHeight = 20.sp, lineBreak = Words),
    labelLarge = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp, lineBreak = Words),
    labelMedium = TextStyle(fontFamily = Body, fontSize = 13.sp, lineHeight = 18.sp, lineBreak = Words),
)
