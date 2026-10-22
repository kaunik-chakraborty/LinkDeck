package com.linkdeck.android.core.typography

import android.app.Activity
import androidx.annotation.FontRes
import androidx.annotation.StyleRes
import com.linkdeck.android.R
import java.util.Locale

/**
 * Curated typography catalog for LinkDeck offering System Default and 6 distinct modern typefaces.
 */
enum class AppFont(
    val key: String,
    val displayName: String,
    val description: String,
    @FontRes val fontRes: Int?,
    @StyleRes val themeOverlayRes: Int
) {
    SYSTEM(
        key = "system",
        displayName = "System Default",
        description = "Standard device system typeface",
        fontRes = null,
        themeOverlayRes = R.style.ThemeOverlay_LinkDeck_Font_System
    ),
    INTER(
        key = "inter",
        displayName = "Inter",
        description = "Sans serif designed for screen readability",
        fontRes = R.font.font_inter,
        themeOverlayRes = R.style.ThemeOverlay_LinkDeck_Font_Inter
    ),
    OUTFIT(
        key = "outfit",
        displayName = "Outfit",
        description = "Modern circular geometric sans",
        fontRes = R.font.font_outfit,
        themeOverlayRes = R.style.ThemeOverlay_LinkDeck_Font_Outfit
    ),
    MANROPE(
        key = "manrope",
        displayName = "Manrope",
        description = "Geometric sans serif",
        fontRes = R.font.font_manrope,
        themeOverlayRes = R.style.ThemeOverlay_LinkDeck_Font_Manrope
    ),
    DM_SANS(
        key = "dm_sans",
        displayName = "DM Sans",
        description = "Rounded sans serif",
        fontRes = R.font.font_dm_sans,
        themeOverlayRes = R.style.ThemeOverlay_LinkDeck_Font_DmSans
    ),
    SPACE_GROTESK(
        key = "space_grotesk",
        displayName = "Space Grotesk",
        description = "Tech-forward mono-hybrid grotesque",
        fontRes = R.font.font_space_grotesk,
        themeOverlayRes = R.style.ThemeOverlay_LinkDeck_Font_SpaceGrotesk
    ),
    PLUS_JAKARTA_SANS(
        key = "plus_jakarta_sans",
        displayName = "Plus Jakarta Sans",
        description = "Warm geometric sans with open curves",
        fontRes = R.font.font_plus_jakarta_sans,
        themeOverlayRes = R.style.ThemeOverlay_LinkDeck_Font_PlusJakartaSans
    );

    companion object {
        fun fromKey(key: String?): AppFont {
            // Keep saved selections usable after replacing the restricted font files.
            return when (key?.lowercase(Locale.ROOT)) {
                "satoshi" -> INTER
                "general_sans" -> MANROPE
                "cabinet_grotesk" -> DM_SANS
                else -> entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: INTER
            }
        }

        fun applyFontTheme(activity: Activity, fontKey: String?) {
            val font = fromKey(fontKey)
            activity.theme.applyStyle(font.themeOverlayRes, true)
        }
    }
}
