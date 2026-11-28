package com.flivoro.tile8auncher.data

import androidx.compose.runtime.Immutable

enum class TileSize {
    SMALL,   // 1x1 unit
    MEDIUM,  // 2x2 unit (standard square)
    WIDE,    // 4x2 unit (standard wide rectangle)
    LARGE    // 4x4 unit (large square)
}

enum class TileType {
    APP,
    CLOCK,
    BATTERY,
    WEATHER,
    CALENDAR,
    PHOTOS,
    STORE,
    DESKTOP,
    READING_LIST,
    SETTINGS,
    INTERNET_EXPLORER,
    MAIL,
    MONEY
}

enum class FlipAnimationMode(val displayName: String, val description: String) {
    CLASSIC("Classic", "Windows 8.1 continuous tile flip and expansion"),
    MODERN("Modern", "Smooth expanding card from tile to full screen")
}

/** Transient source geometry captured from the actual phone Start photo grid. */
@Immutable
data class PhoneTilePictureCrop(
    val leftPx: Float,
    val topPx: Float,
    val gridWidthPx: Float,
    val gridHeightPx: Float,
    val widthPx: Float,
    val heightPx: Float,
    val extendOutsideGrid: Boolean = false,
)

@Immutable
data class TileModel(
    val id: String,
    val title: String,
    val packageName: String? = null,
    val activityName: String? = null,
    val size: TileSize = TileSize.MEDIUM,
    val colorValue: Long = 0xFF0078D7,
    /**
     * True when [colorValue] is owned by Tile8's automatic app-accent extractor.
     * A manual Customize color always clears this flag so future accent refreshes never
     * overwrite a color the user deliberately chose.
     */
    val usesAppAccent: Boolean = false,
    val tileType: TileType = TileType.APP,
    val iconGlyph: String = "",
    val groupName: String = "Start",
    val order: Int = 0,
    // Optional Windows Start snap position. Null keeps legacy first-fit packing.
    val startBand: Int? = null,
    val startColumn: Int? = null,
    val startRow: Int? = null,
    /** Stable Windows Start group identity; the visible [groupName] may be empty or duplicated. */
    val groupId: String = "",
    /** Launch-only crop; never persisted as part of the Start layout. */
    val phonePictureCrop: PhoneTilePictureCrop? = null,
)

@Immutable
data class AppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val firstInstallTime: Long = 0L,
)

@Immutable
data class AppSection(
    val letter: String,
    val apps: List<AppInfo>,
)
