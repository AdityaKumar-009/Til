package com.flivoro.tile8auncher.ui.phone

/** Shared appearance policy for Windows Phone 8.1 and Windows 10 Mobile. */
internal fun isPhoneOrMessagesApp(title: String): Boolean =
    title.equals("Phone", ignoreCase = true) ||
        title.equals("Dialer", ignoreCase = true) ||
        title.equals("Messages", ignoreCase = true) ||
        title.equals("Messaging", ignoreCase = true)

/** Stock Metro tiles and the Phone/Messages shortcuts follow the selected accent. */
internal fun usesPhoneThemeAccent(
    tileId: String,
    title: String,
    hasManualColor: Boolean,
): Boolean = !hasManualColor && (tileId.startsWith("tile_") ||
    isPhoneOrMessagesApp(title))

/** Brand-colored tiles must never replace Metro stock or manual colors. */
internal fun canUsePhoneBrandColor(
    tileId: String,
    title: String,
    hasManualColor: Boolean,
    isDiscoLayered: Boolean,
): Boolean = isDiscoLayered && !usesPhoneThemeAccent(tileId, title, false) &&
    !hasManualColor

/**
 * Reuse the exact Start tile's resolved color in W10M All Apps. The caller
 * supplies the already-resolved (shared-pins/manual/theme) tile color; only
 * supported third-party layered artwork may override it.
 */
internal fun resolvePhoneTileBackgroundArgb(
    tileId: String,
    title: String,
    baseColor: Long,
    layeredAccent: Long?,
    manualColor: Boolean,
    discoLayered: Boolean,
    wallpaperAccent: Long? = null,
    solidAccent: Long? = null,
): Long = when {
    // Accent-only Start never inherits a hidden photo or app-brand color.
    solidAccent != null && !manualColor -> solidAccent
    // Stock Lumia/Metro tiles and the Phone/Messages shortcuts track the
    // wallpaper-derived accent unless the user chose a tile color explicitly.
    usesPhoneThemeAccent(tileId, title, manualColor) && wallpaperAccent != null ->
        wallpaperAccent
    canUsePhoneBrandColor(tileId, title, manualColor, discoLayered) ->
        layeredAccent ?: baseColor
    else -> baseColor
}

/** Match WP8.1's 30-unit glyph within a 52-unit app-list icon plate. */
internal fun phoneAllAppsGlyphSizeDp(plateSideDp: Float): Float =
    plateSideDp * (30f / 52f)

internal fun phoneAllAppsSettingsGlyphSizeDp(plateSideDp: Float): Float =
    plateSideDp * (27f / 52f)

internal fun phoneAllAppsFallbackSizeSp(plateSideDp: Float): Float =
    plateSideDp * (22f / 52f)
