package com.example.keyboard

import android.graphics.Color

data class KeyboardThemeSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val backgroundColor: Int,
    val toolbarColor: Int,
    val keyColor: Int,
    val keyPressedColor: Int,
    val specialKeyColor: Int,
    val actionKeyColor: Int,
    val actionKeyTextColor: Int,
    val textColor: Int,
    val subTextColor: Int,
    val accentColor: Int,
    val dividerColor: Int
)

object KeyboardThemes {
    val all: List<KeyboardThemeSpec> = listOf(
        KeyboardThemeSpec(
            id = "obsidian_teal",
            name = "Obsidian Teal",
            subtitle = "Default signature dark",
            backgroundColor = Color.parseColor("#0D1210"),
            toolbarColor = Color.parseColor("#111715"),
            keyColor = Color.parseColor("#252D2A"),
            keyPressedColor = Color.parseColor("#35443F"),
            specialKeyColor = Color.parseColor("#19211E"),
            actionKeyColor = Color.parseColor("#64D2B4"),
            actionKeyTextColor = Color.parseColor("#062019"),
            textColor = Color.parseColor("#F1F7F4"),
            subTextColor = Color.parseColor("#8CA29A"),
            accentColor = Color.parseColor("#64D2B4"),
            dividerColor = Color.parseColor("#1D2824")
        ),
        KeyboardThemeSpec(
            id = "emerald_forest",
            name = "Emerald Forest",
            subtitle = "Deep green with bright mint",
            backgroundColor = Color.parseColor("#071410"),
            toolbarColor = Color.parseColor("#0B1D17"),
            keyColor = Color.parseColor("#143027"),
            keyPressedColor = Color.parseColor("#1F473A"),
            specialKeyColor = Color.parseColor("#0E221B"),
            actionKeyColor = Color.parseColor("#34D399"),
            actionKeyTextColor = Color.parseColor("#042016"),
            textColor = Color.parseColor("#ECFDF5"),
            subTextColor = Color.parseColor("#7EB8A4"),
            accentColor = Color.parseColor("#34D399"),
            dividerColor = Color.parseColor("#153329")
        ),
        KeyboardThemeSpec(
            id = "midnight_cyan",
            name = "Midnight Cyan",
            subtitle = "Cool slate with electric cyan",
            backgroundColor = Color.parseColor("#0B1117"),
            toolbarColor = Color.parseColor("#0F1720"),
            keyColor = Color.parseColor("#1E293B"),
            keyPressedColor = Color.parseColor("#2E3E57"),
            specialKeyColor = Color.parseColor("#141E2B"),
            actionKeyColor = Color.parseColor("#38BDF8"),
            actionKeyTextColor = Color.parseColor("#062030"),
            textColor = Color.parseColor("#F1F5F9"),
            subTextColor = Color.parseColor("#8FA3BA"),
            accentColor = Color.parseColor("#38BDF8"),
            dividerColor = Color.parseColor("#1B2838")
        ),
        KeyboardThemeSpec(
            id = "amoled_black",
            name = "AMOLED Pure",
            subtitle = "True black battery saver",
            backgroundColor = Color.parseColor("#000000"),
            toolbarColor = Color.parseColor("#0A0A0A"),
            keyColor = Color.parseColor("#1C1F1E"),
            keyPressedColor = Color.parseColor("#2D3331"),
            specialKeyColor = Color.parseColor("#121413"),
            actionKeyColor = Color.parseColor("#2DD4BF"),
            actionKeyTextColor = Color.parseColor("#04221E"),
            textColor = Color.parseColor("#FFFFFF"),
            subTextColor = Color.parseColor("#8A9491"),
            accentColor = Color.parseColor("#2DD4BF"),
            dividerColor = Color.parseColor("#1A1D1C")
        ),
        KeyboardThemeSpec(
            id = "warm_amber",
            name = "Warm Charcoal",
            subtitle = "Charcoal keys with gold accent",
            backgroundColor = Color.parseColor("#12100E"),
            toolbarColor = Color.parseColor("#181512"),
            keyColor = Color.parseColor("#2B2622"),
            keyPressedColor = Color.parseColor("#3D3630"),
            specialKeyColor = Color.parseColor("#1F1B18"),
            actionKeyColor = Color.parseColor("#F59E0B"),
            actionKeyTextColor = Color.parseColor("#241502"),
            textColor = Color.parseColor("#FAF6F2"),
            subTextColor = Color.parseColor("#A89D93"),
            accentColor = Color.parseColor("#F59E0B"),
            dividerColor = Color.parseColor("#26211D")
        )
    )

    fun byId(id: String): KeyboardThemeSpec =
        all.firstOrNull { it.id == id } ?: all.first()
}
