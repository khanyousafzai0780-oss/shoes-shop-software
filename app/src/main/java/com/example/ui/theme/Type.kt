package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.i18n.AppLanguage

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val NotoNastaliqUrduFamily = FontFamily(
    Font(R.font.noto_nastaliq_urdu, FontWeight.Normal),
    Font(R.font.noto_nastaliq_urdu, FontWeight.Bold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium)
)

fun mehmaanTypography(language: AppLanguage): Typography {
    return if (language == AppLanguage.URDU) {
        // Generous lineHeight prevents Nastaliq vertical clipping
        Typography(
            displaySmall = TextStyle(
                fontFamily = NotoNastaliqUrduFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                lineHeight = 46.sp
            ),
            headlineMedium = TextStyle(
                fontFamily = NotoNastaliqUrduFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                lineHeight = 40.sp
            ),
            headlineSmall = TextStyle(
                fontFamily = NotoNastaliqUrduFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                lineHeight = 36.sp
            ),
            titleLarge = TextStyle(
                fontFamily = NotoNastaliqUrduFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                lineHeight = 34.sp
            ),
            titleMedium = TextStyle(
                fontFamily = NotoNastaliqUrduFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                lineHeight = 30.sp
            ),
            titleSmall = TextStyle(
                fontFamily = NotoNastaliqUrduFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 26.sp
            ),
            bodyLarge = TextStyle(
                fontFamily = NotoNastaliqUrduFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                lineHeight = 28.sp
            ),
            bodyMedium = TextStyle(
                fontFamily = NotoNastaliqUrduFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                lineHeight = 25.sp
            ),
            bodySmall = TextStyle(
                fontFamily = NotoNastaliqUrduFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 22.sp
            ),
            labelLarge = TextStyle(
                fontFamily = NotoNastaliqUrduFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                lineHeight = 26.sp
            ),
            labelMedium = TextStyle(
                fontFamily = NotoNastaliqUrduFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 22.sp
            ),
            labelSmall = TextStyle(
                fontFamily = NotoNastaliqUrduFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 11.sp,
                lineHeight = 20.sp
            )
        )
    } else {
        Typography(
            displaySmall = TextStyle(
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                lineHeight = 36.sp
            ),
            headlineMedium = TextStyle(
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                lineHeight = 30.sp
            ),
            headlineSmall = TextStyle(
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                lineHeight = 26.sp
            ),
            titleLarge = TextStyle(
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                lineHeight = 24.sp
            ),
            titleMedium = TextStyle(
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                lineHeight = 22.sp
            ),
            titleSmall = TextStyle(
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                lineHeight = 20.sp
            ),
            bodyLarge = TextStyle(
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                lineHeight = 22.sp
            ),
            bodyMedium = TextStyle(
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                lineHeight = 19.sp
            ),
            bodySmall = TextStyle(
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 17.sp
            ),
            labelLarge = TextStyle(
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 20.sp
            ),
            labelMedium = TextStyle(
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp
            ),
            labelSmall = TextStyle(
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 14.sp
            )
        )
    }
}
