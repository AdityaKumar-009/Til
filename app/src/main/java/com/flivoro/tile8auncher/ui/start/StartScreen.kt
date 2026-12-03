package com.flivoro.tile8auncher.ui.start

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.withFrameNanos
import com.flivoro.tile8auncher.ui.phone.ClassicPhoneEditMotion
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import android.os.SystemClock
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.flivoro.tile8auncher.data.AppsRepository
import com.flivoro.tile8auncher.data.TileModel
import com.flivoro.tile8auncher.data.TileSize
import com.flivoro.tile8auncher.features.HostedWidgetTile
import com.flivoro.tile8auncher.features.LauncherFeatureRuntime
import com.flivoro.tile8auncher.features.LauncherFeatureStore
import com.flivoro.tile8auncher.features.MasterLaunchAnimation
import com.flivoro.tile8auncher.features.passiveDoubleTap
import com.flivoro.tile8auncher.features.performStartDoubleTapAction
import com.flivoro.tile8auncher.ui.animation.StartEntranceKind
import com.flivoro.tile8auncher.ui.animation.StartEntranceMotion
import com.flivoro.tile8auncher.ui.components.MetroIcon
import com.flivoro.tile8auncher.ui.components.StartPersonalization
import com.flivoro.tile8auncher.ui.components.WindowsTileFace
import com.flivoro.tile8auncher.ui.components.PhoneTilePicture
import com.flivoro.tile8auncher.ui.components.TileWallpaperCanvasTransform
import com.flivoro.tile8auncher.ui.components.WindowsTileView
import com.flivoro.tile8auncher.ui.components.borrowedPhoneScene
import com.flivoro.tile8auncher.ui.components.storyLaunchActor
import com.flivoro.tile8auncher.ui.animation.LaunchOrigin
import com.flivoro.tile8auncher.ui.components.elasticHorizontalScroll
import com.flivoro.tile8auncher.ui.components.rememberStartAppIcon
import com.flivoro.tile8auncher.ui.theme.WindowsTypography
import com.flivoro.tile8auncher.ui.theme.toTileColor
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

private const val START_WITHIN_GROUP_SPACING_DP = 8f
private const val START_GROUP_GUTTER_DP = 24f
private const val START_END_GROUP_DROP_ZONE_DP = 32f
private const val START_NEW_GROUP_SEPARATOR_WIDTH_DP = 7f
private const val START_NEW_GROUP_SEPARATOR_VERTICAL_INSET_DP = 4f
private const val START_GROUP_LABEL_HEIGHT_DP = 24f
private const val TILE_REORDER_DURATION_MS = 180
private const val TILE_REORDER_DWELL_MS = 260L
private const val TILE_REORDER_RESTORE_DWELL_MS = 180L
private const val TILE_DROP_GHOST_ALPHA = 0.30f

private data class EntranceViewportSnapshot(
    val startBand: Int,
    val startOffsetPx: Int,
)

private data class GroupDialogRequest(
    val title: String,
    val initialValue: String,
    val selectedIds: Set<String>,
    val renameWholeGroup: Boolean,
    val groupId: String? = null,
)

private data class StartBandDropTarget(
    val key: String,
    val groupId: String,
    val groupName: String,
    val continuationIndex: Int,
    val columns: Int,
    val rows: Int,
    val cellPx: Float,
    val gapPx: Float,
    val bounds: Rect,
)

private data class StartTileGridPosition(
    val groupId: String,
    val groupName: String,
    val continuationIndex: Int,
    val column: Int,
    val row: Int,
    val columns: Int,
    val rows: Int,
)

private data class StartGridDropKey(
    val groupId: String,
    val groupName: String,
    val continuationIndex: Int,
    val column: Int,
    val row: Int,
)

private data class StartGroupGutterDropTarget(
    val key: String,
    val beforeGroupId: String?,
    val bounds: Rect,
)

private data class SemanticStartGroup(
    val firstBandIndex: Int,
    val bands: List<StartTileBand>,
)

private sealed interface StartDropProposal {
    data class Grid(
        val key: StartGridDropKey,
    ) : StartDropProposal

    data class NewGroup(
        val gutterKey: String,
        val beforeGroupId: String?,
    ) : StartDropProposal
}

private class StartTileMotionState {
    val translation = Animatable(Offset.Zero, Offset.VectorConverter)
    var naturalTopLeft: Offset? = null
    var lastPreviewRevision: Int = Int.MIN_VALUE
}

private data class StartWallpaperScrollFrame(
    val isScrolling: Boolean,
    val firstIndex: Int,
    val firstOffsetPx: Int,
    val visibleOffsets: List<Pair<Any, Int>>,
)

internal fun absoluteStartScrollPx(
    itemWidthsPx: List<Float>,
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
): Float {
    val index = firstVisibleItemIndex.coerceIn(0, itemWidthsPx.size)
    var before = 0f
    for (i in 0 until index) before += itemWidthsPx[i]
    return (before + firstVisibleItemScrollOffset).coerceAtLeast(0f)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StartScreen(
    tiles: List<TileModel>,
    appsRepository: AppsRepository,
    onTileClick: (tile: TileModel, bounds: Rect) -> Unit,
    onTileLongClick: (tile: TileModel) -> Unit,
    onUninstallApp: (packageName: String) -> Unit = {},
    onPowerClick: () -> Unit,
    onSearchClick: () -> Unit,
    onAddAppsClick: () -> Unit,
    onNavigateToAllApps: () -> Unit,
    onTypeToSearch: (String) -> Unit = { onSearchClick() },
    onCharmsClick: () -> Unit = {},
    onTilesChanged: (List<TileModel>) -> Unit = {},
    initialWallpaperScrollPx: Float = 0f,
    onWallpaperScrollOffsetChanged: (Float) -> Unit = {},
    tilePictureMode: Boolean = false,
    tileWallpaperStyle: Int = 0,
    modifier: Modifier = Modifier,
    launchingTileId: String? = null,
    borrowedLaunchStyle: MasterLaunchAnimation? = null,
    borrowedLaunchSelectedId: String? = null,
    borrowedLaunchProgress: () -> Float = { 0f },
    entranceRequest: Int = 0,
    entranceKind: StartEntranceKind = StartEntranceKind.RETURN,
    entranceEnabled: Boolean = true,
    prehideForEntrance: Boolean = false,
    interactionEnabled: Boolean = true,
    listState: LazyListState = rememberLazyListState(),
) {
    val context = LocalContext.current
    val dragDensity = LocalDensity.current
    val entrance = remember { Animatable(0f) }
    var playingKind by remember { mutableStateOf(entranceKind) }
    val scope = rememberCoroutineScope()
    var lastStartedRequest by remember { mutableIntStateOf(Int.MIN_VALUE) }
    var entranceRunning by remember { mutableStateOf(false) }
    var showBandOverview by remember { mutableStateOf(false) }
    var viewportSnapshot by remember {
        mutableStateOf(EntranceViewportSnapshot(startBand = 0, startOffsetPx = 0))
    }
    var semanticOriginSnapshot by remember {
        mutableStateOf(EntranceViewportSnapshot(startBand = 0, startOffsetPx = 0))
    }

    // Start customization state. packStartTiles remains the single geometry source; drag can now
    // persist a snapped band/column/row so intentional Windows-style gaps survive recomposition.
    var selectedTileIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val desktopEditActive = selectedTileIds.isNotEmpty()
    val editWobbleMillis = remember { mutableFloatStateOf(0f) }
    val editWobbleProgress = animateFloatAsState(
        if (desktopEditActive) 1f else 0f, tween(200), label = "desktop-edit-wobble",
    )
    LaunchedEffect(desktopEditActive) {
        if (desktopEditActive) {
            val start = withFrameNanos { it }
            while (true) withFrameNanos { now ->
                editWobbleMillis.floatValue = (now - start) / 1_000_000f
            }
        } else editWobbleMillis.floatValue = 0f
    }
    var dragTiles by remember { mutableStateOf<List<TileModel>?>(null) }
    var draggingTileId by remember { mutableStateOf<String?>(null) }
    // The held tile is driven from the absolute pointer position in window coordinates.
    // This avoids accumulated-delta loss when child layouts recompose, scroll or consume events.
    var dragPointerWindow by remember { mutableStateOf(Offset.Zero) }
    var dragContactOffset by remember { mutableStateOf(Offset.Zero) }
    var dragOriginBounds by remember { mutableStateOf(Rect.Zero) }
    var lastGridDrop by remember { mutableStateOf<StartGridDropKey?>(null) }
    var pendingDropProposal by remember { mutableStateOf<StartDropProposal?>(null) }
    var appliedDropProposal by remember { mutableStateOf<StartDropProposal?>(null) }
    var previewJob by remember { mutableStateOf<Job?>(null) }
    var dragPreviewRevision by remember { mutableIntStateOf(0) }
    var dragAutoScrollActive by remember { mutableStateOf(false) }
    var dragFolderTarget by remember { mutableStateOf<String?>(null) }
    var dragFolderSince by remember { mutableStateOf(0L) }
    var dragFolderProgress by remember { mutableFloatStateOf(0f) }
    val folderHaptics = LocalHapticFeedback.current
    var dragStartGridPositions by remember {
        mutableStateOf<Map<String, StartTileGridPosition>>(emptyMap())
    }
    var packedGridPositions by remember {
        mutableStateOf<Map<String, StartTileGridPosition>>(emptyMap())
    }
    var dragNewGroupId by remember { mutableStateOf<String?>(null) }
    var activeGutterKey by remember { mutableStateOf<String?>(null) }
    var tileViewportBounds by remember { mutableStateOf(Rect.Zero) }
    var showResizeChoices by remember { mutableStateOf(false) }
    var openFolderTile by remember { mutableStateOf<TileModel?>(null) }
    var groupDialog by remember { mutableStateOf<GroupDialogRequest?>(null) }
    var trackedWallpaperScrollPx by remember {
        mutableFloatStateOf(
            initialWallpaperScrollPx.takeIf(Float::isFinite)?.coerceAtLeast(0f) ?: 0f,
        )
    }
    val tileBounds = remember { mutableMapOf<String, Rect>() }
    val reorderMotionStates = remember { mutableMapOf<String, StartTileMotionState>() }
    val reorderMotionJobs = remember { mutableMapOf<String, Job>() }
    val bandDropTargets = remember { mutableMapOf<String, StartBandDropTarget>() }
    val gutterDropTargets = remember { mutableMapOf<String, StartGroupGutterDropTarget>() }
    val tileGridPositions = remember { mutableMapOf<String, StartTileGridPosition>() }

    val latestInteractionEnabled = rememberUpdatedState(interactionEnabled)
    val latestOnTileClick = rememberUpdatedState(onTileClick)
    val latestOnTileLongClick = rememberUpdatedState(onTileLongClick)
    val latestOnTilesChanged = rememberUpdatedState(onTilesChanged)
    val latestOnWallpaperScrollOffsetChanged = rememberUpdatedState(onWallpaperScrollOffsetChanged)
    val externalPinnedRevision = LauncherFeatureRuntime.pinnedTilesRevision
    val liveTilesRevision = LauncherFeatureRuntime.liveTilesRevision
    val startAppearanceRevision = LauncherFeatureRuntime.startAppearanceRevision
    val showStartGroupHeadings = remember(startAppearanceRevision) {
        LauncherFeatureStore.showStartGroupHeadings(context)
    }
    val doubleTapAction = LauncherFeatureStore.doubleTapAction(context)

    // Widget picker / backup restore run outside MainActivity by design. A tiny process-local revision
    // refreshes only the persisted tile list; it does not touch navigation or entrance requests.
    LaunchedEffect(externalPinnedRevision) {
        if (externalPinnedRevision > 0) {
            val reloaded = withContext(Dispatchers.IO) { appsRepository.loadPinnedTiles() }
            if (reloaded.map { it.id } != tiles.map { it.id } || reloaded != tiles) {
                latestOnTilesChanged.value(reloaded)
            }
        }
    }

    // Screen-off must prepare frame zero before Android reveals this window again. This is a
    // rendering gate only; StartEntranceMotion itself is intentionally untouched.
    LaunchedEffect(prehideForEntrance) {
        if (prehideForEntrance) {
            entrance.stop()
            entranceRunning = false
            lastStartedRequest = Int.MIN_VALUE
            entrance.snapTo(0f)
            selectedTileIds = emptySet()
            previewJob?.cancel()
            previewJob = null
            dragAutoScrollActive = false
            dragTiles = null
            draggingTileId = null
            dragPointerWindow = Offset.Zero
            dragContactOffset = Offset.Zero
            dragStartGridPositions = emptyMap()
            pendingDropProposal = null
            appliedDropProposal = null
            lastGridDrop = null
            activeGutterKey = null
            dragNewGroupId = null
            openFolderTile = null
            groupDialog = null
        }
    }

    LaunchedEffect(entranceRequest, entranceEnabled, prehideForEntrance, tiles.isNotEmpty()) {
        if (tiles.isEmpty()) {
            entrance.stop()
            entranceRunning = false
            lastStartedRequest = Int.MIN_VALUE
            entrance.snapTo(0f)
            return@LaunchedEffect
        }
        if (prehideForEntrance) return@LaunchedEffect
        if (!entranceEnabled) {
            entrance.stop()
            entranceRunning = false
            lastStartedRequest = entranceRequest
            entrance.snapTo(1f)
            return@LaunchedEffect
        }
        if (entranceRequest == lastStartedRequest) {
            entrance.snapTo(1f)
            return@LaunchedEffect
        }

        lastStartedRequest = entranceRequest
        viewportSnapshot = EntranceViewportSnapshot(
            startBand = listState.firstVisibleItemIndex,
            startOffsetPx = listState.firstVisibleItemScrollOffset,
        )
        entrance.stop()
        playingKind = entranceKind
        entrance.snapTo(0f)
        entranceRunning = true
        try {
            entrance.animateTo(
                targetValue = 1f,
                animationSpec = tween(StartEntranceMotion.durationMillis(playingKind), easing = LinearEasing),
            )
        } finally {
            entranceRunning = false
        }
    }

    LaunchedEffect(interactionEnabled) {
        if (!interactionEnabled) {
            showBandOverview = false
            selectedTileIds = emptySet()
            previewJob?.cancel()
            previewJob = null
            dragAutoScrollActive = false
            dragTiles = null
            draggingTileId = null
            dragPointerWindow = Offset.Zero
            dragContactOffset = Offset.Zero
            dragStartGridPositions = emptyMap()
            pendingDropProposal = null
            appliedDropProposal = null
            lastGridDrop = null
            activeGutterKey = null
            dragNewGroupId = null
            openFolderTile = null
            groupDialog = null
        }
    }

    // A horizontal Start pan is direct manipulation, not another entrance animation.
    // If the user starts swiping while STARTUP/RETURN is still settling, finish that
    // motion immediately. Otherwise later bands entering from the right keep their
    // staggered scale and appear to rise vertically as they come into view.
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress && entranceRunning) {
            entrance.stop()
            entranceRunning = false
            entrance.snapTo(1f)
        }
    }

    // Entering selection/customize mode must leave Start in a fully settled geometry. Otherwise
    // an unfinished RETURN/STARTUP transform can reappear when selection ends and a newly composed
    // band enters from the right.
    LaunchedEffect(selectedTileIds.isNotEmpty()) {
        if (selectedTileIds.isNotEmpty() && entrance.value < 0.999f) {
            entrance.stop()
            entranceRunning = false
            entrance.snapTo(1f)
        }
    }

    LaunchedEffect(tiles.map { it.id }) {
        val validIds = tiles.mapTo(mutableSetOf()) { it.id }
        reorderMotionJobs.keys.filterNot { it in validIds }.forEach { id ->
            reorderMotionJobs.remove(id)?.cancel()
            reorderMotionStates.remove(id)
        }
        selectedTileIds = selectedTileIds.filterTo(mutableSetOf()) { it in validIds }
        if (draggingTileId !in validIds) {
            previewJob?.cancel()
            previewJob = null
            dragAutoScrollActive = false
            dragTiles = null
            draggingTileId = null
            dragPointerWindow = Offset.Zero
            dragContactOffset = Offset.Zero
            dragStartGridPositions = emptyMap()
            pendingDropProposal = null
            appliedDropProposal = null
            lastGridDrop = null
            activeGutterKey = null
            dragNewGroupId = null
        }
    }

    BackHandler(
        enabled = interactionEnabled &&
            (showBandOverview || selectedTileIds.isNotEmpty() || openFolderTile != null || groupDialog != null),
    ) {
        when {
            groupDialog != null -> groupDialog = null
            openFolderTile != null -> openFolderTile = null
            showBandOverview -> showBandOverview = false
            selectedTileIds.isNotEmpty() -> {
                selectedTileIds = emptySet()
                showResizeChoices = false
                previewJob?.cancel()
                previewJob = null
                dragAutoScrollActive = false
                dragTiles = null
                draggingTileId = null
                dragPointerWindow = Offset.Zero
                dragContactOffset = Offset.Zero
                dragStartGridPositions = emptyMap()
                pendingDropProposal = null
                appliedDropProposal = null
                lastGridDrop = null
                activeGutterKey = null
                dragNewGroupId = null
            }
        }
    }

    fun openTileOrFolder(tile: TileModel, bounds: Rect) {
        val folderPackages = LauncherFeatureStore.folderPackages(context, tile.id)
        if (folderPackages.isNotEmpty()) {
            openFolderTile = tile
        } else {
            latestOnTileClick.value(tile, bounds)
        }
    }

    fun handleTileClick(tile: TileModel, bounds: Rect) {
        if (!latestInteractionEnabled.value) return
        if (selectedTileIds.isNotEmpty()) {
            selectedTileIds = if (tile.id in selectedTileIds) selectedTileIds - tile.id else selectedTileIds + tile.id
            showResizeChoices = false
            return
        }
        if (!entranceRunning) {
            openTileOrFolder(tile, bounds)
            return
        }

        // Keep the frame that produced the live bounds. The launch overlay can then start from the
        // same transformed tile while the motion stops. Folder opening uses the same stop point.
        scope.launch {
            entrance.stop()
            entranceRunning = false
            if (latestInteractionEnabled.value) openTileOrFolder(tile, bounds)
        }
    }

    fun beginTileDrag(
        tile: TileModel,
        bounds: Rect,
        pointerWindow: Offset = bounds.center,
    ) {
        if (!latestInteractionEnabled.value) return

        fun enterCustomization() {
            previewJob?.cancel()
            previewJob = null
            showBandOverview = false
            openFolderTile = null
            selectedTileIds = setOf(tile.id)
            showResizeChoices = false
            dragTiles = tiles.toList()
            dragFolderTarget = null
            dragFolderProgress = 0f
            draggingTileId = tile.id
            dragOriginBounds = bounds
            dragPointerWindow = pointerWindow
            dragContactOffset = Offset(
                x = (pointerWindow.x - bounds.left).coerceIn(0f, bounds.width),
                y = (pointerWindow.y - bounds.top).coerceIn(0f, bounds.height),
            )
            dragStartGridPositions = packedGridPositions.ifEmpty { tileGridPositions.toMap() }
            dragPreviewRevision++
            pendingDropProposal = null
            appliedDropProposal = null
            lastGridDrop = null
            activeGutterKey = null
            dragNewGroupId = "group:${System.currentTimeMillis()}:${tile.id}"
        }

        // Activate synchronously on the long-press frame. Entrance animation cleanup can finish
        // independently; the pointer must never wait for an Animatable coroutine.
        if (entranceRunning) {
            entranceRunning = false
            scope.launch {
                entrance.stop()
                entrance.snapTo(1f)
            }
        }
        enterCustomization()
    }

    fun visualTileBounds(tileId: String): Rect? {
        val natural = tileBounds[tileId] ?: return null
        val translation = reorderMotionStates[tileId]?.translation?.value ?: Offset.Zero
        return natural.translate(translation)
    }

    fun dragVisualTopLeft(): Offset =
        Offset(
            x = dragPointerWindow.x - dragContactOffset.x,
            y = dragPointerWindow.y - dragContactOffset.y,
        )

    fun dragVisualCenter(): Offset {
        val topLeft = dragVisualTopLeft()
        return Offset(
            x = topLeft.x + dragOriginBounds.width / 2f,
            y = topLeft.y + dragOriginBounds.height / 2f,
        )
    }

    fun applyDropProposal(
        proposal: StartDropProposal,
        finalDrop: Boolean,
    ) {
        val draggedId = draggingTileId ?: return
        val base = tiles.toList()
        // Freeze every tile at the exact grid position it occupied when the drag started. Windows
        // tiles have explicit row/column positions; leaving most Tile8 tiles as first-fit/null was
        // why one hover could make half a group reshuffle. Only true conflicts are released.
        val anchoredBase = base.map { tile ->
            val position = dragStartGridPositions[tile.id]
            if (position == null) {
                tile
            } else {
                tile.copy(
                    groupId = position.groupId,
                    groupName = position.groupName,
                    startBand = position.continuationIndex,
                    startColumn = position.column,
                    startRow = position.row,
                )
            }
        }
        val dragged = anchoredBase.firstOrNull { it.id == draggedId } ?: return

        when (proposal) {
            is StartDropProposal.NewGroup -> {
                activeGutterKey = proposal.gutterKey

                // Windows shows the separator while hovering the gutter, but it does not rip the
                // source tile into a new group before release. Commit the group only on drop.
                if (!finalDrop) return

                val newGroupId = dragNewGroupId ?: "group:${System.currentTimeMillis()}:$draggedId"
                dragNewGroupId = newGroupId
                val nextTiles = moveDraggedTileToNewGroup(
                    tiles = anchoredBase,
                    draggedId = draggedId,
                    newGroupId = newGroupId,
                    insertBeforeGroupId = proposal.beforeGroupId,
                )
                if (nextTiles != dragTiles) {
                    dragTiles = nextTiles
                    dragPreviewRevision++
                }
                appliedDropProposal = proposal
                lastGridDrop = null
            }

            is StartDropProposal.Grid -> {
                activeGutterKey = null
                val key = proposal.key
                val targetBand = bandDropTargets.values.firstOrNull {
                    it.groupId == key.groupId &&
                        it.continuationIndex == key.continuationIndex
                } ?: return

                val span = dragged.size.startTileSpan()
                val conflictIds = dragStartGridPositions
                    .filter { (id, position) ->
                        id != draggedId &&
                            position.groupId == key.groupId &&
                            position.continuationIndex == key.continuationIndex &&
                            gridRectanglesOverlap(
                                columnA = key.column,
                                rowA = key.row,
                                columnsA = span.columns,
                                rowsA = span.rows,
                                columnB = position.column,
                                rowB = position.row,
                                columnsB = position.columns,
                                rowsB = position.rows,
                            )
                    }
                    .keys

                var working = moveDraggedTileToExistingGroup(
                    tiles = anchoredBase,
                    draggedId = draggedId,
                    targetGroupId = key.groupId,
                    targetGroupName = targetBand.groupName,
                )

                working = working.map { tile ->
                    when {
                        tile.id == draggedId -> tile.copy(
                            groupId = key.groupId,
                            groupName = targetBand.groupName,
                            startBand = key.continuationIndex,
                            startColumn = key.column,
                            startRow = key.row,
                        )
                        tile.id in conflictIds -> tile.copy(
                            startBand = null,
                            startColumn = null,
                            startRow = null,
                        )
                        else -> tile
                    }
                }

                val nextTiles = normalizeStartTileOrder(working)
                if (nextTiles != dragTiles) {
                    dragTiles = nextTiles
                    dragPreviewRevision++
                }
                appliedDropProposal = proposal
                lastGridDrop = key
            }
        }
    }

    fun scheduleDropProposal(proposal: StartDropProposal?) {
        if (draggingTileId == null) return
        if (proposal == pendingDropProposal) return

        pendingDropProposal = proposal
        previewJob?.cancel()
        previewJob = null

        if (proposal == null) {
            activeGutterKey = null
            // Narrow anti-bounce fix: a pointer can briefly fall between two hit rectangles while
            // crossing a cell/band boundary. Do not immediately send displaced neighbours back to
            // their old slots and then forward again one frame later. Keep the existing preview
            // for a short grace period; if the pointer really left the grid, the normal existing
            // FLIP animation restores the original layout once.
            previewJob = scope.launch {
                delay(TILE_REORDER_RESTORE_DWELL_MS)
                if (draggingTileId != null && pendingDropProposal == null) {
                    val originalTiles = tiles.toList()
                    if (dragTiles != originalTiles) {
                        dragTiles = originalTiles
                        dragPreviewRevision++
                    }
                    appliedDropProposal = null
                    lastGridDrop = null
                }
            }
            return
        }

        if (proposal is StartDropProposal.NewGroup) {
            // Keep the Windows separator immediate, but give the previous grid preview the same
            // tiny grace period. This removes only the repeated neighbour back-and-forth; the
            // dragged-tile, ghost, entrance, press and all other animations remain untouched.
            activeGutterKey = proposal.gutterKey
            previewJob = scope.launch {
                delay(TILE_REORDER_RESTORE_DWELL_MS)
                if (draggingTileId != null && pendingDropProposal == proposal) {
                    val originalTiles = tiles.toList()
                    if (dragTiles != originalTiles) {
                        dragTiles = originalTiles
                        dragPreviewRevision++
                    }
                    appliedDropProposal = null
                    lastGridDrop = null
                }
            }
            return
        }

        activeGutterKey = null
        previewJob = scope.launch {
            delay(TILE_REORDER_DWELL_MS)
            if (draggingTileId != null && pendingDropProposal == proposal) {
                applyDropProposal(proposal, finalDrop = false)
            }
        }
    }

    fun proposalAt(visualCenter: Offset): StartDropProposal? {
        val draggedId = draggingTileId ?: return null
        val dragged = tiles.firstOrNull { it.id == draggedId } ?: return null

        gutterDropTargets.values
            .firstOrNull { target -> target.bounds.contains(visualCenter) }
            ?.let { gutter ->
                return StartDropProposal.NewGroup(
                    gutterKey = gutter.key,
                    beforeGroupId = gutter.beforeGroupId,
                )
            }

        val viewport = tileViewportBounds
        val candidates = bandDropTargets.values
            .filter { target -> viewport == Rect.Zero || target.bounds.overlaps(viewport) }
        val targetBand = candidates.firstOrNull { it.bounds.contains(visualCenter) }
            ?: candidates.minByOrNull { distanceSquaredToRect(visualCenter, it.bounds) }
            ?: return null

        val span = dragged.size.startTileSpan()
        if (span.columns > targetBand.columns || span.rows > targetBand.rows) return null

        val stepPx = (targetBand.cellPx + targetBand.gapPx).coerceAtLeast(1f)
        val tileWidthPx =
            span.columns * targetBand.cellPx + (span.columns - 1) * targetBand.gapPx
        val tileHeightPx =
            span.rows * targetBand.cellPx + (span.rows - 1) * targetBand.gapPx
        val visualLeft = visualCenter.x - tileWidthPx / 2f
        val visualTop = visualCenter.y - tileHeightPx / 2f
        val rawColumn = (visualLeft - targetBand.bounds.left) / stepPx
        val rawRow = (visualTop - targetBand.bounds.top) / stepPx

        val previousKey = when (val pending = pendingDropProposal) {
            is StartDropProposal.Grid -> pending.key
            else -> (appliedDropProposal as? StartDropProposal.Grid)?.key
        }?.takeIf {
            it.groupId == targetBand.groupId &&
                it.continuationIndex == targetBand.continuationIndex
        }

        val column = snapStartCell(
            rawCell = rawColumn,
            previousCell = previousKey?.column,
            maxStart = targetBand.columns - span.columns,
        )
        val row = snapStartCell(
            rawCell = rawRow,
            previousCell = previousKey?.row,
            maxStart = targetBand.rows - span.rows,
        )

        return StartDropProposal.Grid(
            StartGridDropKey(
                groupId = targetBand.groupId,
                groupName = targetBand.groupName,
                continuationIndex = targetBand.continuationIndex,
                column = column,
                row = row,
            ),
        )
    }

    fun folderCandidateAt(pointer: Offset): String? {
        val source = tiles.firstOrNull { it.id == draggingTileId } ?: return null
        val pkg = source.packageName ?: return null
        if (LauncherFeatureStore.widgetStackIds(context, source.id).isNotEmpty()) return null
        return tiles.firstOrNull { target ->
            target.id != source.id &&
                LauncherFeatureStore.widgetStackIds(context, target.id).isEmpty() &&
                (target.packageName?.let { it != pkg } == true ||
                    LauncherFeatureStore.folderPackages(context, target.id).let { it.isNotEmpty() && pkg !in it }) &&
                visualTileBounds(target.id)?.let { bounds ->
                    bounds.width > 0f && bounds.height > 0f &&
                    kotlin.math.abs(pointer.x - bounds.center.x) <= bounds.width * .32f &&
                    kotlin.math.abs(pointer.y - bounds.center.y) <= bounds.height * .32f &&
                    tileViewportBounds.contains(pointer)
                } == true
        }?.id
    }

    fun updateDragFolderHover(now: Long, allow: Boolean) {
        val candidate = if (allow) folderCandidateAt(dragPointerWindow) else null
        if (candidate != dragFolderTarget) {
            dragFolderTarget = candidate
            dragFolderSince = now
            dragFolderProgress = 0f
            // A pending reorder must not move the intended folder target
            // away during the hold. Keep the last applied preview intact.
            if (candidate != null) {
                previewJob?.cancel()
                previewJob = null
                pendingDropProposal = appliedDropProposal
            }
        }
        if (candidate != null) {
            val progress = ((now - dragFolderSince) / 500f).coerceIn(0f, 1f)
            if (progress >= 1f && dragFolderProgress < 1f) {
                folderHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            dragFolderProgress = progress
        }
    }

    fun mergeDraggedDesktopTile(sourceId: String, targetId: String): List<TileModel>? {
        val source = tiles.firstOrNull { it.id == sourceId } ?: return null
        val target = tiles.firstOrNull { it.id == targetId } ?: return null
        val sourcePackage = source.packageName ?: return null
        val existing = LauncherFeatureStore.folderPackages(context, target.id)
        val targetPackages = if (existing.isNotEmpty()) existing else listOfNotNull(target.packageName)
        if (targetPackages.isEmpty() || sourcePackage in targetPackages) return null
        val folder = if (existing.isNotEmpty()) target else target.copy(
            id = "folder_${System.currentTimeMillis()}",
            title = "Folder", packageName = null, activityName = null,
            usesAppAccent = false, tileType = com.flivoro.tile8auncher.data.TileType.APP,
            iconGlyph = "app",
        )
        LauncherFeatureStore.setFolderPackages(context, folder.id, (targetPackages + sourcePackage).distinct())
        return normalizeStartTileOrder(tiles.filterNot { it.id == sourceId }
            .map { if (it.id == targetId) folder else it })
    }

    fun moveDraggedPointer(pointerWindow: Offset) {
        if (draggingTileId == null) return
        dragPointerWindow = pointerWindow
        updateDragFolderHover(SystemClock.uptimeMillis(), !dragAutoScrollActive)
        if (dragFolderTarget == null) scheduleDropProposal(proposalAt(dragVisualCenter()))
    }

    fun finishTileDrag(commit: Boolean) {
        val draggedId = draggingTileId ?: return
        val heldTopLeft = dragVisualTopLeft()

        previewJob?.cancel()
        previewJob = null
        dragAutoScrollActive = false

        val hoverWasPending = dragFolderTarget != null
        val folderResult = if (commit && latestInteractionEnabled.value &&
            draggedId in selectedTileIds && dragFolderProgress >= 1f &&
            dragFolderTarget == folderCandidateAt(dragPointerWindow)) {
            dragFolderTarget?.let { mergeDraggedDesktopTile(draggedId, it) }
        } else null
        dragFolderTarget = null
        dragFolderProgress = 0f
        if (commit && folderResult == null) {
            val pending = pendingDropProposal
            val visibleProposal = appliedDropProposal

            // The visible preview is the user's contract. During the anti-bounce dwell a newer
            // pending grid candidate may exist, but the neighbours and ghost still represent the
            // last APPLIED proposal. Committing that newer invisible candidate was the remaining
            // source of "ghost says here, tile lands there" drops. A visible new-group separator
            // is the one exception: it is immediate, so it owns release while active.
            val releaseProposal = when {
                hoverWasPending -> proposalAt(dragVisualCenter()) ?: visibleProposal
                pending is StartDropProposal.NewGroup &&
                    activeGutterKey == pending.gutterKey -> pending
                visibleProposal != null -> visibleProposal
                else -> proposalAt(dragVisualCenter()) ?: pending
            }

            releaseProposal?.let { proposal ->
                pendingDropProposal = proposal
                applyDropProposal(proposal, finalDrop = true)
            }
        } else if (dragTiles != null && dragTiles != tiles) {
            // Cancel/rejected drop: neighbors should glide back instead of snapping home.
            dragPreviewRevision++
        }

        // Seed the dragged tile's FLIP state from the actual finger position so release animates
        // into the ghost/source cell instead of teleporting when the floating proxy disappears.
        reorderMotionStates[draggedId]?.let { motion ->
            motion.naturalTopLeft = heldTopLeft
            motion.lastPreviewRevision = dragPreviewRevision - 1
        }

        val result = folderResult ?: dragTiles
        draggingTileId = null
        dragPointerWindow = Offset.Zero
        dragContactOffset = Offset.Zero
        dragStartGridPositions = emptyMap()
        pendingDropProposal = null
        appliedDropProposal = null
        lastGridDrop = null
        activeGutterKey = null
        dragNewGroupId = null
        dragTiles = null

        if (commit && latestInteractionEnabled.value && result != null && result != tiles) {
            if (folderResult != null) selectedTileIds = emptySet()
            latestOnTilesChanged.value(result)
        }
    }

    fun openBandOverview() {
        if (!interactionEnabled) return
        semanticOriginSnapshot = EntranceViewportSnapshot(
            startBand = listState.firstVisibleItemIndex,
            startOffsetPx = listState.firstVisibleItemScrollOffset,
        )
        selectedTileIds = emptySet()
        showResizeChoices = false
        if (entranceRunning) {
            scope.launch {
                entrance.stop()
                entranceRunning = false
                entrance.snapTo(1f)
                showBandOverview = true
            }
        } else {
            showBandOverview = true
        }
    }

    fun zoomBackToSemanticOrigin() {
        if (!interactionEnabled) return
        scope.launch {
            // At p==1 the source geometry is visually irrelevant, so restore the detailed
            // LazyRow underneath first. The same semantic proxies then expand back into the
            // exact scroll position that was visible before the minus button was pressed.
            listState.scrollToItem(
                semanticOriginSnapshot.startBand,
                semanticOriginSnapshot.startOffsetPx,
            )
            showBandOverview = false
        }
    }

    fun zoomToBand(index: Int) {
        if (!interactionEnabled) return
        scope.launch {
            if (entranceRunning) {
                entrance.stop()
                entranceRunning = false
            }
            entrance.snapTo(1f)

            // Synchronize semantic views before revealing the detailed Start surface.
            listState.scrollToItem(index)
            showBandOverview = false
        }
    }

    // Keep direct manipulation alive at the horizontal edges. Windows 8.1 lets a held
    // Start tile travel beyond the current viewport; programmatic scrolling keeps the pointer
    // anchored while LazyRow reveals the next/previous band.
    LaunchedEffect(draggingTileId) {
        if (draggingTileId == null) return@LaunchedEffect
        val edgePx = with(dragDensity) { 88.dp.toPx() }
        val maxStepPx = with(dragDensity) { 12.dp.toPx() }
        while (draggingTileId != null) {
            val viewport = tileViewportBounds
            if (viewport.width > 0f && dragPointerWindow != Offset.Zero) {
                val pointerX = dragPointerWindow.x
                val leftStrength = ((viewport.left + edgePx - pointerX) / edgePx).coerceIn(0f, 1f)
                val rightStrength = ((pointerX - (viewport.right - edgePx)) / edgePx).coerceIn(0f, 1f)

                val step = when {
                    rightStrength > 0f && listState.canScrollForward ->
                        maxStepPx * rightStrength * rightStrength
                    leftStrength > 0f && listState.canScrollBackward ->
                        -maxStepPx * leftStrength * leftStrength
                    else -> 0f
                }

                updateDragFolderHover(SystemClock.uptimeMillis(), step == 0f)
                if (step != 0f) {
                    dragAutoScrollActive = true
                    val consumed = listState.scrollBy(step)
                    if (kotlin.math.abs(consumed) > 0.5f) {
                        delay(16L)
                        if (draggingTileId != null) {
                            scheduleDropProposal(proposalAt(dragVisualCenter()))
                        }
                        dragAutoScrollActive = false
                        continue
                    }
                    dragAutoScrollActive = false
                }
            }
            delay(16L)
        }
    }

    val entranceProgress = if (prehideForEntrance) 0f else entrance.value
    val overviewProgress by animateFloatAsState(
        targetValue = if (showBandOverview && interactionEnabled) 1f else 0f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
    )
    val semanticZoomActive = showBandOverview || overviewProgress > 0.001f
    val visibleTiles = dragTiles ?: tiles

    Box(
        modifier = modifier
            .desktopStartInput(
                enabled = interactionEnabled && !entranceRunning && launchingTileId == null,
                onZoom = { zoomIn ->
                    if (zoomIn) { if (showBandOverview) zoomBackToSemanticOrigin() }
                    else if (!showBandOverview) openBandOverview()
                },
                onEscape = {
                    when {
                        showBandOverview -> { zoomBackToSemanticOrigin(); true }
                        selectedTileIds.isNotEmpty() -> { selectedTileIds = emptySet(); true }
                        else -> false
                    }
                },
                onSearch = onTypeToSearch,
                onCharms = onCharmsClick,
                onScroll = { delta -> scope.launch { listState.scrollBy(delta * 48f * dragDensity.density) } },
            )
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .passiveDoubleTap {
                if (interactionEnabled && selectedTileIds.isEmpty() && openFolderTile == null) {
                    performStartDoubleTapAction(
                        context = context,
                        action = doubleTapAction,
                        onSearch = onSearchClick,
                        onAllApps = onNavigateToAllApps,
                        onCharms = onCharmsClick,
                    )
                }
            },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(modifier = Modifier.height(18.dp))

            // Start Screen Header: unchanged Windows 8.1 chrome and entrance alpha.
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .storyLaunchActor("desktop-start-heading", LaunchOrigin.START, sourceCandidate = false)
                    .graphicsLayer { alpha = StartEntranceMotion.headerAlpha(entranceProgress, playingKind) },
            ) {
                val availableWidth = maxWidth
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    val isCompact = availableWidth < 400.dp
                    val isVeryNarrow = availableWidth < 280.dp
                    val controlSize = when {
                        isVeryNarrow -> 26.dp
                        isCompact -> 28.dp
                        else -> 32.dp
                    }
                    val avatarSize = when {
                        isVeryNarrow -> 28.dp
                        isCompact -> 30.dp
                        else -> 34.dp
                    }
                    val controlSpacing = when {
                        isVeryNarrow -> 2.dp
                        isCompact -> 6.dp
                        else -> 14.dp
                    }
                    val titleSize = when {
                        isVeryNarrow -> 32.sp
                        isCompact -> 36.sp
                        else -> 42.sp
                    }

                    Text(
                        text = "Start",
                        style = WindowsTypography.displayLarge.copy(fontSize = titleSize),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(controlSpacing),
                    ) {
                        if (availableWidth >= 400.dp) {
                            Text(
                                text = "Aditya Kumar",
                                style = WindowsTypography.titleMedium.copy(fontSize = 15.sp),
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(avatarSize)
                                .background(Color(0xFFEEEEEE))
                                .border(1.dp, Color.White)
                                .combinedClickable(
                                    enabled = interactionEnabled && selectedTileIds.isEmpty(),
                                    onClick = onCharmsClick,
                                    onLongClick = onAddAppsClick,
                                )
                                .semantics { contentDescription = "Open charms" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "AK",
                                style = WindowsTypography.titleMedium.copy(
                                    fontSize = if (isVeryNarrow) 11.sp else 13.sp,
                                    color = Color(0xFF1E1E1E),
                                ),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(controlSize)
                                .clickable(
                                    enabled = interactionEnabled && selectedTileIds.isEmpty(),
                                    onClick = onPowerClick,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            MetroIcon("power", color = Color.White, size = if (isVeryNarrow) 18.dp else 20.dp)
                        }

                        Box(
                            modifier = Modifier
                                .size(controlSize)
                                .clickable(
                                    enabled = interactionEnabled && selectedTileIds.isEmpty(),
                                    onClick = onSearchClick,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            MetroIcon("search", color = Color.White, size = if (isVeryNarrow) 18.dp else 20.dp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val layoutWidth = maxWidth - 48.dp
                val hasVisibleGroupLabels = remember(visibleTiles, showStartGroupHeadings) {
                    showStartGroupHeadings && visibleTiles.any { tile ->
                        tile.groupName.isNotBlank() &&
                            !(tile.effectiveStartGroupId() == "legacy:Start" && tile.groupName == "Start")
                    }
                }
                val groupLabelHeightDp = if (hasVisibleGroupLabels) START_GROUP_LABEL_HEIGHT_DP else 0f
                val tileAreaHeight = (maxHeight - groupLabelHeightDp.dp).coerceAtLeast(1.dp)
                val metrics = remember(layoutWidth, tileAreaHeight) {
                    calculateStartGridMetrics(
                        availableWidthDp = layoutWidth.value,
                        availableHeightDp = tileAreaHeight.value,
                    )
                }
                val density = LocalDensity.current
                val viewportWidthPx = with(density) { layoutWidth.toPx() }
                val viewportHeightPx = with(density) { maxHeight.toPx() }
                val bandWidthPx = with(density) { metrics.bandWidthDp.dp.toPx() }
                val bandExtentPx = with(density) {
                    metrics.bandWidthDp.dp.toPx() + START_WITHIN_GROUP_SPACING_DP.dp.toPx()
                }

                val tileSnapshot by remember(visibleTiles) { derivedStateOf { visibleTiles.toList() } }
                val packed = remember(tileSnapshot, metrics.rows, metrics.columns) {
                    packStartTiles(
                        tiles = tileSnapshot,
                        maxRows = metrics.rows,
                        maxColumns = metrics.columns,
                    )
                }

                val currentPackedGridPositions = remember(packed) {
                    buildMap<String, StartTileGridPosition> {
                        packed.bands.forEach { band ->
                            band.tiles.forEach { placed ->
                                put(
                                    placed.tile.id,
                                    StartTileGridPosition(
                                        groupId = band.groupId,
                                        groupName = band.groupName,
                                        continuationIndex = band.continuationIndex,
                                        column = placed.column,
                                        row = placed.row,
                                        columns = placed.columns,
                                        rows = placed.rows,
                                    ),
                                )
                            }
                        }
                    }
                }
                SideEffect {
                    packedGridPositions = currentPackedGridPositions
                }

                // LazyRow items are not equal-width once Windows group gutters are included.
                // Track the wallpaper from actual visible-item motion so crossing a group/band
                // boundary cannot teleport the background.
                val bandItemWidthsPx = remember(packed.bands, metrics.bandWidthDp, density.density) {
                    packed.bands.mapIndexed { index, band ->
                        val previous = packed.bands.getOrNull(index - 1)
                        val startsNewGroup = previous != null && previous.groupId != band.groupId
                        val leadingDp = when {
                            index == 0 -> 0f
                            startsNewGroup -> START_GROUP_GUTTER_DP
                            else -> START_WITHIN_GROUP_SPACING_DP
                        }
                        val trailingDp =
                            if (index == packed.bands.lastIndex) START_END_GROUP_DROP_ZONE_DP else 0f
                        with(density) {
                            (metrics.bandWidthDp + leadingDp + trailingDp).dp.toPx()
                        }
                    }
                }

                val latestBandItemWidthsPx = rememberUpdatedState(bandItemWidthsPx)

                LaunchedEffect(listState, bandItemWidthsPx.isNotEmpty()) {
                    if (bandItemWidthsPx.isEmpty()) return@LaunchedEffect

                    var previousOffsets = emptyMap<Any, Int>()
                    var previousFirstIndex: Int? = null
                    var wasScrolling = false

                    snapshotFlow {
                        StartWallpaperScrollFrame(
                            isScrolling = listState.isScrollInProgress,
                            firstIndex = listState.firstVisibleItemIndex,
                            firstOffsetPx = listState.firstVisibleItemScrollOffset,
                            visibleOffsets = listState.layoutInfo.visibleItemsInfo.map { info ->
                                info.key to info.offset
                            },
                        )
                    }.collect { frame ->
                        val widths = latestBandItemWidthsPx.value
                        if (widths.isEmpty()) return@collect

                        val currentOffsets = frame.visibleOffsets.toMap()
                        if (!trackedWallpaperScrollPx.isFinite()) {
                            trackedWallpaperScrollPx = absoluteStartScrollPx(
                                itemWidthsPx = widths,
                                firstVisibleItemIndex = frame.firstIndex,
                                firstVisibleItemScrollOffset = frame.firstOffsetPx,
                            )
                        } else if (previousOffsets.isNotEmpty()) {
                            val commonDelta = frame.visibleOffsets.firstNotNullOfOrNull {
                                    (key, currentOffset) ->
                                previousOffsets[key]?.let { previousOffset ->
                                    previousOffset - currentOffset
                                }
                            }

                            when {
                                // Real list motion advances the wallpaper by the same consumed
                                // pixels. Reflow while stationary only refreshes the baseline.
                                (frame.isScrolling || wasScrolling || dragAutoScrollActive) &&
                                    commonDelta != null -> {
                                    trackedWallpaperScrollPx =
                                        (trackedWallpaperScrollPx + commonDelta).coerceAtLeast(0f)
                                }

                                // scrollToItem can replace every visible key in one frame without
                                // entering an animated scroll. That is a genuine navigation jump,
                                // so resolve its exact world coordinate from the variable widths.
                                currentOffsets.keys.none { it in previousOffsets } &&
                                    previousFirstIndex != null &&
                                    frame.firstIndex != previousFirstIndex -> {
                                    trackedWallpaperScrollPx = absoluteStartScrollPx(
                                        itemWidthsPx = widths,
                                        firstVisibleItemIndex = frame.firstIndex,
                                        firstVisibleItemScrollOffset = frame.firstOffsetPx,
                                    )
                                }
                            }
                        }

                        previousOffsets = currentOffsets
                        previousFirstIndex = frame.firstIndex
                        wasScrolling = frame.isScrolling
                        latestOnWallpaperScrollOffsetChanged.value(trackedWallpaperScrollPx)
                    }
                }

                val canScrollTiles =
                    interactionEnabled && draggingTileId == null && !semanticZoomActive
                val rowModifier = Modifier
                    .fillMaxSize()
                    // Keep the detailed Start surface geometrically fixed while the semantic
                    // layer reuses its exact tile coordinates. This avoids a second independent
                    // scale/fade animation fighting the shared-position morph.
                    .then(if (canScrollTiles) Modifier.elasticHorizontalScroll(listState) else Modifier)
                    .graphicsLayer {
                        alpha = if (semanticZoomActive) 0f else 1f
                    }

                Box(
                    Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { coordinates ->
                            if (coordinates.isAttached) tileViewportBounds = coordinates.boundsInWindow()
                        }
                        .pointerInput(interactionEnabled, launchingTileId, semanticZoomActive) {
                            if (!interactionEnabled || launchingTileId != null || semanticZoomActive) {
                                return@pointerInput
                            }

                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val viewport = tileViewportBounds
                                if (viewport == Rect.Zero) return@awaitEachGesture

                                val downInWindow = Offset(
                                    x = viewport.left + down.position.x,
                                    y = viewport.top + down.position.y,
                                )
                                val hitId = tileBounds.keys
                                    .lastOrNull { tileId ->
                                        visualTileBounds(tileId)?.contains(downInWindow) == true
                                    }
                                    ?: return@awaitEachGesture
                                val hitTile = tiles.firstOrNull { it.id == hitId }
                                    ?: return@awaitEachGesture

                                val longPress = awaitLongPressOrCancellation(down.id)
                                    ?: return@awaitEachGesture
                                val bounds = visualTileBounds(hitId) ?: return@awaitEachGesture
                                val currentViewport = tileViewportBounds
                                if (currentViewport == Rect.Zero) return@awaitEachGesture

                                val heldPointerWindow = Offset(
                                    x = currentViewport.left + longPress.position.x,
                                    y = currentViewport.top + longPress.position.y,
                                )
                                beginTileDrag(
                                    tile = hitTile,
                                    bounds = bounds,
                                    pointerWindow = heldPointerWindow,
                                )
                                moveDraggedPointer(heldPointerWindow)

                                // After long-press, the stable viewport owns the stream at Initial
                                // pass. We use the absolute pointer coordinate, not accumulated
                                // deltas, so no child re-layout or consumed event can make the tile
                                // lag behind or detach from the finger.
                                var completed = false
                                try {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: break
                                    if (event.changes.count { it.pressed } > 1 ||
                                        draggingTileId != hitId || hitId !in selectedTileIds ||
                                        !latestInteractionEnabled.value) break
                                    val liveViewport = tileViewportBounds
                                    if (liveViewport != Rect.Zero) {
                                        moveDraggedPointer(
                                            Offset(
                                                x = liveViewport.left + change.position.x,
                                                y = liveViewport.top + change.position.y,
                                            ),
                                        )
                                    }

                                    change.consume()
                                    if (!change.pressed) {
                                        completed = true
                                        break
                                    }
                                }

                                } finally {
                                    finishTileDrag(commit = completed && draggingTileId == hitId &&
                                        hitId in selectedTileIds && latestInteractionEnabled.value)
                                }
                            }
                        },
                ) {
                    LazyRow(
                        state = listState,
                        userScrollEnabled = canScrollTiles,
                        modifier = rowModifier,
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        itemsIndexed(
                            items = packed.bands,
                            key = { _, band -> band.key },
                        ) { bandIndex, band ->
                            val cellPx = with(density) { metrics.cellDp.dp.toPx() }
                            val gapPx = with(density) { metrics.gapDp.dp.toPx() }
                            val previousBand = packed.bands.getOrNull(bandIndex - 1)
                            val startsNewGroup = previousBand != null && previousBand.groupId != band.groupId
                            val leadingSpacingDp = when {
                                bandIndex == 0 -> 0f
                                startsNewGroup -> START_GROUP_GUTTER_DP
                                else -> START_WITHIN_GROUP_SPACING_DP
                            }
                            val leadingSpacingPx = with(density) { leadingSpacingDp.dp.toPx() }
                            val trailingEndDp = if (bandIndex == packed.bands.lastIndex) {
                                START_END_GROUP_DROP_ZONE_DP
                            } else {
                                0f
                            }
                            val trailingEndPx = with(density) { trailingEndDp.dp.toPx() }
                            val labelHeightPx = with(density) { groupLabelHeightDp.dp.toPx() }
                            val gutterKey = "start-group-gutter:${band.groupId}:before"
                            val startGutterKey = "start-group-gutter:start"
                            val endGutterKey = "start-group-gutter:end"
                            val visibleGroupName = band.groupName.takeIf {
                                showStartGroupHeadings &&
                                    it.isNotBlank() &&
                                    !(band.groupId == "legacy:Start" && it == "Start")
                            }

                            DisposableEffect(band.key, startsNewGroup, trailingEndDp) {
                                onDispose {
                                    bandDropTargets.remove(band.key)
                                    if (startsNewGroup) gutterDropTargets.remove(gutterKey)
                                    if (bandIndex == 0) gutterDropTargets.remove(startGutterKey)
                                    if (trailingEndDp > 0f) gutterDropTargets.remove(endGutterKey)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .width((metrics.bandWidthDp + leadingSpacingDp + trailingEndDp).dp)
                                    .height((metrics.bandHeightDp + groupLabelHeightDp).dp)
                                    .onGloballyPositioned { coordinates ->
                                        if (coordinates.isAttached) {
                                            val whole = coordinates.boundsInWindow()
                                            val bandBounds = Rect(
                                                left = whole.left + leadingSpacingPx,
                                                top = whole.top + labelHeightPx,
                                                right = whole.right - trailingEndPx,
                                                bottom = whole.bottom,
                                            )
                                            bandDropTargets[band.key] = StartBandDropTarget(
                                                key = band.key,
                                                groupId = band.groupId,
                                                groupName = band.groupName,
                                                continuationIndex = band.continuationIndex,
                                                columns = band.columns,
                                                rows = band.rows,
                                                cellPx = cellPx,
                                                gapPx = gapPx,
                                                bounds = bandBounds,
                                            )
                                            if (bandIndex == 0) {
                                                val viewportLeft = tileViewportBounds.left
                                                val desiredWidth = with(density) {
                                                    START_END_GROUP_DROP_ZONE_DP.dp.toPx()
                                                }
                                                gutterDropTargets[startGutterKey] =
                                                    StartGroupGutterDropTarget(
                                                        key = startGutterKey,
                                                        beforeGroupId = band.groupId,
                                                        bounds = Rect(
                                                            left = maxOf(viewportLeft, whole.left - desiredWidth),
                                                            top = whole.top + labelHeightPx,
                                                            right = whole.left,
                                                            bottom = whole.bottom,
                                                        ),
                                                    )
                                            }
                                            if (startsNewGroup) {
                                                gutterDropTargets[gutterKey] = StartGroupGutterDropTarget(
                                                    key = gutterKey,
                                                    beforeGroupId = band.groupId,
                                                    bounds = Rect(
                                                        left = whole.left,
                                                        top = whole.top + labelHeightPx,
                                                        right = whole.left + leadingSpacingPx,
                                                        bottom = whole.bottom,
                                                    ),
                                                )
                                            }
                                            if (trailingEndDp > 0f) {
                                                gutterDropTargets[endGutterKey] = StartGroupGutterDropTarget(
                                                    key = endGutterKey,
                                                    beforeGroupId = null,
                                                    bounds = Rect(
                                                        left = whole.right - trailingEndPx,
                                                        top = whole.top + labelHeightPx,
                                                        right = whole.right,
                                                        bottom = whole.bottom,
                                                    ),
                                                )
                                            }
                                        }
                                    }
                                    .graphicsLayer {
                                        if (
                                            listState.isScrollInProgress ||
                                            selectedTileIds.isNotEmpty() ||
                                            draggingTileId != null
                                        ) {
                                            // While the user is horizontally panning, every band is
                                            // fully settled. Keeping the staggered STARTUP/RETURN
                                            // scale here made bands entering from the right grow
                                            // around a low pivot and therefore appear to move up.
                                            translationX = 0f
                                            transformOrigin = TransformOrigin.Center
                                            scaleX = 1f
                                            scaleY = 1f
                                            alpha = 1f
                                        } else {
                                            val position = StartEntranceMotion.viewportBandPosition(
                                                bandIndex,
                                                viewportSnapshot.startBand,
                                                viewportSnapshot.startOffsetPx,
                                                bandExtentPx,
                                            )
                                            val frame = StartEntranceMotion.frame(
                                                entranceProgress,
                                                position,
                                                playingKind,
                                            )
                                            translationX = StartEntranceMotion.translationX(
                                                frame = frame,
                                                kind = playingKind,
                                                viewportWidthPx = viewportWidthPx,
                                                bandWidthPx = bandWidthPx,
                                            )
                                            transformOrigin = TransformOrigin(
                                                .5f,
                                                viewportHeightPx / (2f * size.height.coerceAtLeast(1f)),
                                            )
                                            scaleX = frame.scale
                                            scaleY = frame.scale
                                            alpha = frame.alpha
                                        }
                                    },
                            ) {
                                if (band.continuationIndex == 0 && visibleGroupName != null) {
                                    Text(
                                        text = visibleGroupName,
                                        color = Color.White.copy(alpha = 0.96f),
                                        style = WindowsTypography.bodyMedium.copy(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Normal,
                                        ),
                                        maxLines = 1,
                                        modifier = Modifier
                                            .offset(x = leadingSpacingDp.dp)
                                            .height(groupLabelHeightDp.dp)
                                            .storyLaunchActor("desktop-group-$bandIndex", LaunchOrigin.START, sourceCandidate = false),
                                    )
                                }

                                if (bandIndex == 0 && activeGutterKey == startGutterKey) {
                                    Box(
                                        modifier = Modifier
                                            // Windows 8.1 uses a deliberately thick, light-gray
                                            // insertion band centered in the blank group gutter.
                                            .offset(
                                                x = (
                                                    -START_END_GROUP_DROP_ZONE_DP / 2f -
                                                        START_NEW_GROUP_SEPARATOR_WIDTH_DP / 2f
                                                    ).dp,
                                            )
                                            .width(START_NEW_GROUP_SEPARATOR_WIDTH_DP.dp)
                                            .fillMaxHeight()
                                            .padding(
                                                top = groupLabelHeightDp.dp +
                                                    START_NEW_GROUP_SEPARATOR_VERTICAL_INSET_DP.dp,
                                                bottom = START_NEW_GROUP_SEPARATOR_VERTICAL_INSET_DP.dp,
                                            )
                                            .background(Color(0xFFD8D8D8).copy(alpha = 0.96f)),
                                    )
                                }
                                if (startsNewGroup && activeGutterKey == gutterKey) {
                                    Box(
                                        modifier = Modifier
                                            .offset(
                                                x = (
                                                    leadingSpacingDp / 2f -
                                                        START_NEW_GROUP_SEPARATOR_WIDTH_DP / 2f
                                                    ).dp,
                                            )
                                            .width(START_NEW_GROUP_SEPARATOR_WIDTH_DP.dp)
                                            .fillMaxHeight()
                                            .padding(
                                                top = groupLabelHeightDp.dp +
                                                    START_NEW_GROUP_SEPARATOR_VERTICAL_INSET_DP.dp,
                                                bottom = START_NEW_GROUP_SEPARATOR_VERTICAL_INSET_DP.dp,
                                            )
                                            .background(Color(0xFFD8D8D8).copy(alpha = 0.96f)),
                                    )
                                }
                                if (trailingEndDp > 0f && activeGutterKey == endGutterKey) {
                                    Box(
                                        modifier = Modifier
                                            .offset(
                                                x = (
                                                    leadingSpacingDp +
                                                        metrics.bandWidthDp +
                                                        trailingEndDp / 2f -
                                                        START_NEW_GROUP_SEPARATOR_WIDTH_DP / 2f
                                                    ).dp,
                                            )
                                            .width(START_NEW_GROUP_SEPARATOR_WIDTH_DP.dp)
                                            .fillMaxHeight()
                                            .padding(
                                                top = groupLabelHeightDp.dp +
                                                    START_NEW_GROUP_SEPARATOR_VERTICAL_INSET_DP.dp,
                                                bottom = START_NEW_GROUP_SEPARATOR_VERTICAL_INSET_DP.dp,
                                            )
                                            .background(Color(0xFFD8D8D8).copy(alpha = 0.96f)),
                                    )
                                }

                                band.tiles.forEach { placed ->
                                    key(placed.tile.id) {
                                        val tile = placed.tile
                                        val appIcon = tile.packageName?.let { rememberStartAppIcon(appsRepository, it) }
                                        val tileWidth = (
                                            placed.columns * metrics.cellDp +
                                                (placed.columns - 1) * metrics.gapDp
                                            ).dp
                                        val tileHeight = (
                                            placed.rows * metrics.cellDp +
                                                (placed.rows - 1) * metrics.gapDp
                                            ).dp
                                        val targetX = (
                                            leadingSpacingDp + placed.column * (metrics.cellDp + metrics.gapDp)
                                            ).dp
                                        val targetY = (
                                            groupLabelHeightDp +
                                                placed.row * (metrics.cellDp + metrics.gapDp)
                                            ).dp
                                        val motionState = remember(tile.id) {
                                            reorderMotionStates.getOrPut(tile.id) {
                                                StartTileMotionState()
                                            }
                                        }
                                        val reorderTranslation = motionState.translation.value
                                        val isDragging = tile.id == draggingTileId
                                        val isSelected = tile.id in selectedTileIds
                                        val selectionScale by animateFloatAsState(
                                            targetValue = when {
                                                isSelected && !isDragging -> 1.05f
                                                desktopEditActive && !isDragging -> .925f
                                                else -> 1f
                                            },
                                            animationSpec = tween(250, easing = FastOutSlowInEasing),
                                            label = "Win81TileSelectionFloat",
                                        )
                                        val widgetIds = LauncherFeatureStore.widgetStackIds(context, tile.id)
                                        val wallpaperTransform = remember(tile.id, borrowedLaunchStyle) {
                                            TileWallpaperCanvasTransform()
                                        }

                                        DisposableEffect(tile.id) {
                                            onDispose {
                                                tileBounds.remove(tile.id)
                                                tileGridPositions.remove(tile.id)
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .offset(x = targetX, y = targetY)
                                                .size(tileWidth, tileHeight)
                                                .zIndex(if (isSelected && !isDragging) 1f else 0f)
                                                .onGloballyPositioned { coordinates ->
                                                    if (coordinates.isAttached) {
                                                        val naturalBounds = coordinates.boundsInWindow()
                                                        val naturalTopLeft = naturalBounds.topLeft
                                                        val previousTopLeft = motionState.naturalTopLeft

                                                        tileBounds[tile.id] = naturalBounds
                                                        tileGridPositions[tile.id] = StartTileGridPosition(
                                                            groupId = band.groupId,
                                                            groupName = band.groupName,
                                                            continuationIndex = band.continuationIndex,
                                                            column = placed.column,
                                                            row = placed.row,
                                                            columns = placed.columns,
                                                            rows = placed.rows,
                                                        )

                                                        val revisionChanged =
                                                            motionState.lastPreviewRevision != dragPreviewRevision

                                                        // A LazyRow scroll can dispose a band and later recreate it.
                                                        // Its persistent FLIP state may still contain the old window
                                                        // coordinate/reorder revision. Treat real horizontal scrolling
                                                        // as a new baseline instead of animating that stale delta;
                                                        // otherwise newly revealed tiles appear to slide vertically.
                                                        if (listState.isScrollInProgress && !isDragging) {
                                                            motionState.naturalTopLeft = naturalTopLeft
                                                            motionState.lastPreviewRevision = dragPreviewRevision
                                                            reorderMotionJobs.remove(tile.id)?.cancel()
                                                            if (motionState.translation.value != Offset.Zero) {
                                                                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                                                    motionState.translation.snapTo(Offset.Zero)
                                                                }
                                                            }
                                                        } else if (
                                                            revisionChanged &&
                                                            previousTopLeft != null &&
                                                            !isDragging
                                                        ) {
                                                            val currentVisual =
                                                                previousTopLeft + motionState.translation.value
                                                            val startDelta = currentVisual - naturalTopLeft
                                                            motionState.naturalTopLeft = naturalTopLeft
                                                            motionState.lastPreviewRevision = dragPreviewRevision

                                                            reorderMotionJobs.remove(tile.id)?.cancel()
                                                            if (
                                                                kotlin.math.abs(startDelta.x) > 0.5f ||
                                                                kotlin.math.abs(startDelta.y) > 0.5f
                                                            ) {
                                                                reorderMotionJobs[tile.id] = scope.launch(
                                                                    start = CoroutineStart.UNDISPATCHED,
                                                                ) {
                                                                    motionState.translation.snapTo(startDelta)
                                                                    motionState.translation.animateTo(
                                                                        Offset.Zero,
                                                                        animationSpec = tween(
                                                                            TILE_REORDER_DURATION_MS,
                                                                            easing = FastOutSlowInEasing,
                                                                        ),
                                                                    )
                                                                    reorderMotionJobs.remove(tile.id)
                                                                }
                                                            } else {
                                                                reorderMotionJobs[tile.id] = scope.launch(
                                                                    start = CoroutineStart.UNDISPATCHED,
                                                                ) {
                                                                    motionState.translation.snapTo(Offset.Zero)
                                                                    reorderMotionJobs.remove(tile.id)
                                                                }
                                                            }
                                                        } else {
                                                            motionState.naturalTopLeft = naturalTopLeft
                                                            if (
                                                                motionState.lastPreviewRevision == Int.MIN_VALUE
                                                            ) {
                                                                motionState.lastPreviewRevision = dragPreviewRevision
                                                            }
                                                        }
                                                    }
                                                }
                                                .graphicsLayer {
                                                    // Motion is visual only: packing, hit targets
                                                    // and FLIP drop anchors remain unchanged.
                                                    val sway = if (!isSelected && !isDragging &&
                                                        dragFolderTarget != tile.id)
                                                        editWobbleProgress.value * dragDensity.density * .35f else 0f
                                                    translationX = reorderTranslation.x +
                                                        ClassicPhoneEditMotion.wobble(tile.id, editWobbleMillis.floatValue, false) * sway
                                                    translationY = reorderTranslation.y +
                                                        ClassicPhoneEditMotion.wobble(tile.id, editWobbleMillis.floatValue, true) * sway
                                                    scaleX = selectionScale
                                                    scaleY = selectionScale
                                                    shadowElevation = if (isSelected && !isDragging) {
                                                        with(dragDensity) { 8.dp.toPx() }
                                                    } else {
                                                        0f
                                                    }
                                                }
                                                // The ORIGINAL visible tile owns the borrowed phone
                                                // exit (not a duplicate overlay). The same clock
                                                // projects every neighboring tile and live tile.
                                                .borrowedPhoneScene(
                                                    style = borrowedLaunchStyle,
                                                    progress = borrowedLaunchProgress,
                                                    source = { tileBounds[tile.id] ?: Rect.Zero },
                                                    viewport = { tileViewportBounds },
                                                    selected = tile.id == borrowedLaunchSelectedId,
                                                    stagger = (1f -
                                                        (placed.row.toFloat() / maxOf(1, metrics.rows)) * .78f -
                                                        (placed.column.toFloat() / maxOf(1, metrics.columns)) * .22f)
                                                        .coerceIn(0f, 1f),
                                                    allApps = false,
                                                    density = dragDensity.density,
                                                    wallpaperTransform = wallpaperTransform.takeIf { tilePictureMode },
                                                )
                                                // During a drag the grid copy is only the live
                                                // placeholder. A separate absolute proxy follows
                                                // the finger, so reflow can never tug the held tile.
                                                .alpha(
                                                    if (tile.id == launchingTileId || isDragging) 0f else 1f,
                                                ),
                                        ) {
                                            // Android widget views are mounted only when the fitted Start entrance is
                                            // settled. During its short/long entrance the ordinary tile face stays in
                                            // the exact existing graphics transform, avoiding AndroidView frame jitter.
                                            if (
                                                widgetIds.isNotEmpty() &&
                                                !entranceRunning &&
                                                interactionEnabled &&
                                                !semanticZoomActive
                                            ) {
                                                HostedWidgetTile(widgetIds = widgetIds, modifier = Modifier.fillMaxSize())
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(4.dp)
                                                        .size(28.dp)
                                                        .background(Color(0xAA180424))
                                                        .combinedClickable(
                                                            enabled = !semanticZoomActive,
                                                            onClick = {
                                                                selectedTileIds = if (tile.id in selectedTileIds) {
                                                                    selectedTileIds - tile.id
                                                                } else {
                                                                    selectedTileIds + tile.id
                                                                }
                                                            },
                                                            onLongClick = {
                                                                tileBounds[tile.id]?.let { beginTileDrag(tile, it) }
                                                            },
                                                        ),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text("⋮", color = Color.White, fontSize = 17.sp)
                                                }
                                            } else {
                                                WindowsTileView(
                                                    tile = tile,
                                                    appIcon = appIcon,
                                                    backgroundContent = if (tilePictureMode) {
                                                        {
                                                            PhoneTilePicture(
                                                                modifier = Modifier.fillMaxSize(),
                                                                wallpaperStyle = tileWallpaperStyle,
                                                                tileLeftPx = 0f, tileTopPx = 0f,
                                                                gridWidthPx = 1f, gridHeightPx = 1f,
                                                                outerWindowTransform = wallpaperTransform::applyTo,
                                                                redrawSignal = {
                                                                    entrance.value
                                                                    listState.firstVisibleItemIndex
                                                                    listState.firstVisibleItemScrollOffset
                                                                    selectionScale
                                                                    reorderTranslation
                                                                    editWobbleProgress.value
                                                                    editWobbleMillis.floatValue
                                                                    Unit
                                                                },
                                                            )
                                                        }
                                                    } else null,
                                                    modifier = Modifier.fillMaxSize()
                                                        .testTag("desktop-start-tile-${tile.id}"),
                                                    onClick = { bounds ->
                                                        if (!semanticZoomActive) {
                                                            handleTileClick(tile, bounds)
                                                        }
                                                    },
                                                    onLongClick = {
                                                        if (!semanticZoomActive) {
                                                            selectedTileIds = setOf(tile.id)
                                                        }
                                                    },
                                                    dragEnabled = false,
                                                )
                                            }

                                            if (isSelected && !isDragging) {
                                                Windows81SelectionCheck(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(top = 4.dp, end = 4.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                    }

                    // Authoritative drop-location hint for the HELD tile only.
                    //
                    // Do NOT calculate this from the latest pointer/pending proposal. The drag
                    // reorder intentionally has a short dwell to suppress cell-boundary bounce,
                    // so a pending candidate can be ahead of the layout currently shown to the
                    // user. Instead, render the ghost from the hidden dragged tile's ACTUAL packed
                    // preview bounds. That invisible grid copy is produced by the same packer that
                    // moved the neighbours and is therefore the single source of truth for:
                    //   neighbour opening == ghost == final committed cell.
                    //
                    // If a newly-applied preview has not completed layout yet, suppress the ghost
                    // for that frame rather than flashing it at the previous/stale coordinates.
                    draggingTileId?.let { draggedId ->
                        val draggedTile = tiles.firstOrNull { it.id == draggedId }
                        val appliedGrid = appliedDropProposal as? StartDropProposal.Grid
                        val appliedKey = appliedGrid?.key
                        val packedPosition = tileGridPositions[draggedId]
                        val packedBounds = tileBounds[draggedId]
                        val previewReady =
                            appliedKey != null &&
                                packedPosition != null &&
                                packedPosition.groupId == appliedKey.groupId &&
                                packedPosition.continuationIndex == appliedKey.continuationIndex &&
                                packedPosition.column == appliedKey.column &&
                                packedPosition.row == appliedKey.row

                        if (
                            draggedTile != null &&
                            previewReady &&
                            packedBounds != null &&
                            tileViewportBounds != Rect.Zero
                        ) {
                            val ghostLeft = packedBounds.left - tileViewportBounds.left
                            val ghostTop = packedBounds.top - tileViewportBounds.top
                            val ghostWidth = with(density) { packedBounds.width.toDp() }
                            val ghostHeight = with(density) { packedBounds.height.toDp() }
                            val ghostIcon = draggedTile.packageName?.let {
                                rememberStartAppIcon(appsRepository, it)
                            }

                            Box(
                                modifier = Modifier
                                    .offset {
                                        androidx.compose.ui.unit.IntOffset(
                                            ghostLeft.roundToInt(),
                                            ghostTop.roundToInt(),
                                        )
                                    }
                                    .size(ghostWidth, ghostHeight)
                                    // Below every ordinary tile (z=0) so a moving neighbor always
                                    // stays fully opaque above the preview. The ghost is therefore
                                    // visible only in the actual opening being made for draggedId.
                                    .zIndex(-0.5f)
                                    .graphicsLayer {
                                        alpha = TILE_DROP_GHOST_ALPHA
                                        clip = true
                                    }
                                    .border(
                                        1.dp,
                                        Color.White.copy(alpha = 0.45f),
                                    ),
                            ) {
                                WindowsTileFace(
                                    tile = draggedTile,
                                    appIcon = ghostIcon,
                                    modifier = Modifier.fillMaxSize(),
                                    backgroundContent = if (tilePictureMode) {
                                        { PhoneTilePicture(Modifier.fillMaxSize(), tileWallpaperStyle,
                                            0f, 0f, 1f, 1f) }
                                    } else null,
                                )
                            }
                        }
                    }

                    draggingTileId?.let { draggedId ->
                        val draggedTile = tiles.firstOrNull { it.id == draggedId }
                        if (draggedTile != null && tileViewportBounds != Rect.Zero) {
                            val span = draggedTile.size.startTileSpan()
                            val dragWidth = (
                                span.columns * metrics.cellDp +
                                    (span.columns - 1) * metrics.gapDp
                                ).dp
                            val dragHeight = (
                                span.rows * metrics.cellDp +
                                    (span.rows - 1) * metrics.gapDp
                                ).dp
                            val dragIcon = draggedTile.packageName?.let {
                                rememberStartAppIcon(appsRepository, it)
                            }
                            val visualTopLeft = dragVisualTopLeft()
                            val localLeft = visualTopLeft.x - tileViewportBounds.left
                            val localTop = visualTopLeft.y - tileViewportBounds.top

                            Box(
                                modifier = Modifier
                                    .offset {
                                        androidx.compose.ui.unit.IntOffset(
                                            localLeft.roundToInt(),
                                            localTop.roundToInt(),
                                        )
                                    }
                                    .size(dragWidth, dragHeight)
                                    .zIndex(100f)
                                    .graphicsLayer {
                                        scaleX = 1.045f
                                        scaleY = 1.045f
                                        shadowElevation = 18f
                                    },
                            ) {
                                WindowsTileFace(
                                    tile = draggedTile,
                                    appIcon = dragIcon,
                                    modifier = Modifier.fillMaxSize(),
                                    backgroundContent = if (tilePictureMode) {
                                        { PhoneTilePicture(Modifier.fillMaxSize(), tileWallpaperStyle,
                                            0f, 0f, 1f, 1f) }
                                    } else null,
                                )
                                Windows81SelectionCheck(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 4.dp, end = 4.dp),
                                )
                            }
                        }
                    }

                    if (draggingTileId != null && dragFolderTarget != null) {
                        val targetBounds = dragFolderTarget?.let(::visualTileBounds)
                        if (targetBounds != null && tileViewportBounds != Rect.Zero) {
                            val armed = dragFolderProgress >= 1f
                            Box(Modifier.offset {
                                androidx.compose.ui.unit.IntOffset(
                                    (targetBounds.left - tileViewportBounds.left).roundToInt(),
                                    (targetBounds.top - tileViewportBounds.top).roundToInt())
                            }.size(with(density) { targetBounds.width.toDp() },
                                with(density) { targetBounds.height.toDp() })
                                .zIndex(101f).border(if (armed) 3.dp else 1.dp, Color.White)
                                .testTag(if (armed) "desktop-folder-drop-ready" else "desktop-folder-drop-hover")) {
                                Box(Modifier.align(Alignment.BottomStart)
                                    .fillMaxWidth(dragFolderProgress.coerceIn(0f, 1f))
                                    .height(4.dp).background(Color.White))
                                Text(if (armed) "Release to group" else "Hold to group",
                                    modifier = Modifier.align(Alignment.TopCenter)
                                        .background(Color.Black.copy(alpha = .88f))
                                        .padding(3.dp),
                                    color = Color.White, fontSize = 11.sp, maxLines = 2)
                            }
                        }
                    }

                    if (semanticZoomActive) {
                        // True semantic zoom: every overview tile is the same logical tile as the
                        // detailed Start tile. Its position is interpolated from the current
                        // scroll-world coordinate into the group overview coordinate. Off-screen
                        // groups therefore travel in from their real left/right positions instead
                        // of appearing as a second cross-faded surface.
                        StartSpatialSemanticZoom(
                            bands = packed.bands,
                            appsRepository = appsRepository,
                            cellDp = metrics.cellDp,
                            gridGapDp = metrics.gapDp,
                            bandWidthDp = metrics.bandWidthDp,
                            bandHeightDp = metrics.bandHeightDp,
                            groupLabelHeightDp = groupLabelHeightDp,
                            bandItemWidthsPx = bandItemWidthsPx,
                            listState = listState,
                            progress = overviewProgress,
                            tilePictureMode = tilePictureMode,
                            tileWallpaperStyle = tileWallpaperStyle,
                            onBandClick = ::zoomToBand,
                            onOutsideClick = ::zoomBackToSemanticOrigin,
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(80f),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 14.dp)
                    .storyLaunchActor("desktop-start-footer", LaunchOrigin.START, sourceCandidate = false),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = (-9).dp)
                        .size(48.dp)
                        .clickable(
                            enabled = interactionEnabled && selectedTileIds.isEmpty(),
                            onClick = onNavigateToAllApps,
                        )
                        .semantics { contentDescription = "All apps" },
                    contentAlignment = Alignment.Center,
                ) {
                    MetroIcon("arrow_down", color = Color.White.copy(alpha = 0.9f), size = 30.dp)
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(48.dp)
                        .clickable(
                            enabled = interactionEnabled && selectedTileIds.isEmpty(),
                            onClick = {
                                if (showBandOverview) {
                                    showBandOverview = false
                                } else {
                                    openBandOverview()
                                }
                            },
                        )
                        .semantics {
                            contentDescription =
                                if (showBandOverview) "Zoom in to Start" else "Zoom out Start"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier.size(18.dp).background(Color(0xFF8A8A8A)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.width(10.dp).height(2.dp).background(Color(0xFF303030)))
                        if (showBandOverview) {
                            Box(Modifier.width(2.dp).height(10.dp).background(Color(0xFF303030)))
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = selectedTileIds.isNotEmpty() && interactionEnabled,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(tween(180, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(120)),
            exit = slideOutVertically(tween(150, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(100)),
        ) {
            val selectedTiles = tiles.filter { it.id in selectedTileIds }
            val canCreateFolder = selectedTiles.size >= 2 && selectedTiles.all { !it.packageName.isNullOrBlank() }
            val selectedWidgetIds = selectedTiles.flatMap { LauncherFeatureStore.widgetStackIds(context, it.id) }
            val canStackWidgets = selectedTiles.size >= 2 &&
                selectedTiles.all { LauncherFeatureStore.widgetStackIds(context, it.id).isNotEmpty() }
            val singlePackage = selectedTiles.singleOrNull()?.packageName
            val selectedLiveTileEnabled = remember(singlePackage, liveTilesRevision) {
                singlePackage?.let { LauncherFeatureStore.isLiveTileEnabled(context, it) }
            }
            val oneGroupId = selectedTiles.map { it.effectiveStartGroupId() }.distinct().singleOrNull()
            val oneGroupName = oneGroupId?.let { id ->
                tiles.firstOrNull { it.effectiveStartGroupId() == id }?.groupName.orEmpty()
            }
            val existingGroups = tiles
                .distinctBy { it.effectiveStartGroupId() }
                .map { it.groupName.trim().ifEmpty { "Start" } }

            StartCustomizationBar(
                selectedTiles = selectedTiles,
                showResizeChoices = showResizeChoices,
                onToggleResizeChoices = { showResizeChoices = !showResizeChoices },
                onResize = { size ->
                    val updated = normalizeStartTileOrder(
                        tiles.map { tile ->
                            if (tile.id in selectedTileIds) {
                                tile.copy(
                                    size = size,
                                    startBand = null,
                                    startColumn = null,
                                    startRow = null,
                                )
                            } else tile
                        },
                    )
                    latestOnTilesChanged.value(updated)
                    showResizeChoices = false
                },
                onUnpin = {
                    selectedTiles.forEach { tile ->
                        LauncherFeatureStore.removeFolder(context, tile.id)
                        LauncherFeatureStore.removeWidgetStack(context, tile.id)
                    }
                    val updated = normalizeStartTileOrder(tiles.filterNot { it.id in selectedTileIds })
                    latestOnTilesChanged.value(updated)
                    selectedTileIds = emptySet()
                    showResizeChoices = false
                },
                onUninstall = singlePackage?.let { packageName ->
                    {
                        onUninstallApp(packageName)
                        selectedTileIds = emptySet()
                        showResizeChoices = false
                    }
                },
                onCustomize = {
                    selectedTiles.singleOrNull()?.let { latestOnTileLongClick.value(it) }
                    selectedTileIds = emptySet()
                    showResizeChoices = false
                },
                liveTileEnabled = selectedLiveTileEnabled,
                onToggleLiveTile = singlePackage?.let { packageName ->
                    {
                        val enabled = LauncherFeatureStore.isLiveTileEnabled(context, packageName)
                        LauncherFeatureStore.setLiveTileEnabled(context, packageName, !enabled)
                    }
                },
                onCreateFolder = if (canCreateFolder) {
                    {
                        val first = selectedTiles.first()
                        val firstIndex = tiles.indexOfFirst { it.id == first.id }.coerceAtLeast(0)
                        val folder = TileModel(
                            id = "folder_${System.currentTimeMillis()}",
                            title = "Folder",
                            size = TileSize.MEDIUM,
                            colorValue = first.colorValue,
                            iconGlyph = "app",
                            groupId = first.effectiveStartGroupId(),
                            groupName = first.groupName,
                            order = firstIndex,
                        )
                        LauncherFeatureStore.setFolderPackages(
                            context,
                            folder.id,
                            selectedTiles.mapNotNull { it.packageName }.distinct(),
                        )
                        val updated = tiles.filterNot { it.id in selectedTileIds }.toMutableList()
                        updated.add(firstIndex.coerceAtMost(updated.size), folder)
                        latestOnTilesChanged.value(normalizeStartTileOrder(updated))
                        selectedTileIds = emptySet()
                    }
                } else null,
                onStackWidgets = if (canStackWidgets) {
                    {
                        val first = selectedTiles.first()
                        val mergedIds = selectedWidgetIds.distinct()
                        LauncherFeatureStore.setWidgetStackIds(context, first.id, mergedIds)
                        selectedTiles.drop(1).forEach { LauncherFeatureStore.removeWidgetStack(context, it.id) }
                        val updated = tiles
                            .filterNot { it.id in selectedTileIds && it.id != first.id }
                            .map { tile ->
                                if (tile.id == first.id) tile.copy(title = "Widget stack", size = TileSize.WIDE)
                                else tile
                            }
                        latestOnTilesChanged.value(normalizeStartTileOrder(updated))
                        selectedTileIds = emptySet()
                    }
                } else null,
                onRenameGroup = oneGroupId?.let { groupId ->
                    {
                        groupDialog = GroupDialogRequest(
                            title = "Name group",
                            initialValue = oneGroupName.orEmpty(),
                            selectedIds = selectedTileIds,
                            renameWholeGroup = true,
                            groupId = groupId,
                        )
                    }
                },
                onMoveGroup = {
                    groupDialog = GroupDialogRequest(
                        title = "Move to group",
                        initialValue = oneGroupName?.takeIf(String::isNotBlank)
                            ?: existingGroups.firstOrNull().orEmpty(),
                        selectedIds = selectedTileIds,
                        renameWholeGroup = false,
                    )
                },
                onCreateGroup = {
                    val selectedIdsSnapshot = selectedTileIds
                    val newGroupId = "group:${System.currentTimeMillis()}"
                    val selected = tiles.filter { it.id in selectedIdsSnapshot }
                    val remaining = tiles.filterNot { it.id in selectedIdsSnapshot }
                    val moved = selected.mapIndexed { index, tile ->
                        tile.copy(
                            groupId = newGroupId,
                            groupName = "",
                            startBand = if (index == 0) 0 else null,
                            startColumn = if (index == 0) 0 else null,
                            startRow = if (index == 0) 0 else null,
                        )
                    }
                    latestOnTilesChanged.value(normalizeStartTileOrder(remaining + moved))
                    selectedTileIds = emptySet()
                    showResizeChoices = false
                },
                onDone = {
                    selectedTileIds = emptySet()
                    showResizeChoices = false
                },
            )
        }
    }

    openFolderTile?.let { folder ->
        StartFolderDialog(
            tile = folder,
            appsRepository = appsRepository,
            onDismiss = { openFolderTile = null },
        )
    }

    groupDialog?.let { request ->
        StartGroupNameDialog(
            title = request.title,
            initialValue = request.initialValue,
            suggestions = tiles.map { it.groupName.trim().ifEmpty { "Start" } }.distinct(),
            onDismiss = { groupDialog = null },
            onConfirm = { newName ->
                val normalizedName = newName.trim()
                val targetGroupId = if (request.renameWholeGroup) {
                    request.groupId
                } else {
                    tiles.firstOrNull {
                        it.groupName.trim().equals(normalizedName, ignoreCase = true)
                    }?.effectiveStartGroupId()
                        ?: "group:${System.currentTimeMillis()}"
                }
                val updated = tiles.map { tile ->
                    when {
                        request.renameWholeGroup &&
                            request.groupId != null &&
                            tile.effectiveStartGroupId() == request.groupId ->
                            tile.copy(groupName = normalizedName)
                        !request.renameWholeGroup && tile.id in request.selectedIds -> tile.copy(
                            groupId = targetGroupId.orEmpty(),
                            groupName = normalizedName,
                            startBand = null,
                            startColumn = null,
                            startRow = null,
                        )
                        else -> tile
                    }
                }
                latestOnTilesChanged.value(normalizeStartTileOrder(updated))
                groupDialog = null
                selectedTileIds = emptySet()
            },
        )
    }
}

internal fun moveDraggedTileToExistingGroup(
    tiles: List<TileModel>,
    draggedId: String,
    targetGroupId: String,
    targetGroupName: String,
): List<TileModel> {
    val dragged = tiles.firstOrNull { it.id == draggedId } ?: return tiles
    if (dragged.effectiveStartGroupId() == targetGroupId) return tiles

    val working = tiles.filterNot { it.id == draggedId }.toMutableList()
    val insertionIndex = working.indexOfLast { it.effectiveStartGroupId() == targetGroupId }
        .let { if (it >= 0) it + 1 else working.size }
    working.add(
        insertionIndex.coerceIn(0, working.size),
        dragged.copy(
            groupId = targetGroupId,
            groupName = targetGroupName,
            startBand = null,
            startColumn = null,
            startRow = null,
        ),
    )
    return normalizeStartTileOrder(working)
}

internal fun moveDraggedTileToNewGroup(
    tiles: List<TileModel>,
    draggedId: String,
    newGroupId: String,
    insertBeforeGroupId: String?,
): List<TileModel> {
    val dragged = tiles.firstOrNull { it.id == draggedId } ?: return tiles
    val working = tiles.filterNot { it.id == draggedId }.toMutableList()
    val insertionIndex = insertBeforeGroupId
        ?.let { groupId -> working.indexOfFirst { it.effectiveStartGroupId() == groupId } }
        ?.takeIf { it >= 0 }
        ?: working.size

    working.add(
        insertionIndex.coerceIn(0, working.size),
        dragged.copy(
            groupId = newGroupId,
            groupName = "",
            startBand = 0,
            startColumn = 0,
            startRow = 0,
        ),
    )
    return normalizeStartTileOrder(working)
}

internal fun snapStartCell(
    rawCell: Float,
    previousCell: Int?,
    maxStart: Int,
    hysteresis: Float = 0.62f,
): Int {
    val max = maxStart.coerceAtLeast(0)
    val previous = previousCell?.coerceIn(0, max)
    if (previous != null && kotlin.math.abs(rawCell - previous) < hysteresis) {
        return previous
    }
    return rawCell.roundToInt().coerceIn(0, max)
}

private fun gridRectanglesOverlap(
    columnA: Int,
    rowA: Int,
    columnsA: Int,
    rowsA: Int,
    columnB: Int,
    rowB: Int,
    columnsB: Int,
    rowsB: Int,
): Boolean =
    columnA < columnB + columnsB &&
        columnA + columnsA > columnB &&
        rowA < rowB + rowsB &&
        rowA + rowsA > rowB

private fun distanceSquaredToRect(point: Offset, rect: Rect): Float {
    val dx = when {
        point.x < rect.left -> rect.left - point.x
        point.x > rect.right -> point.x - rect.right
        else -> 0f
    }
    val dy = when {
        point.y < rect.top -> rect.top - point.y
        point.y > rect.bottom -> point.y - rect.bottom
        else -> 0f
    }
    return dx * dx + dy * dy
}

@Composable
private fun Windows81SelectionCheck(
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(18.dp)) {
        val stroke = (size.minDimension * .12f).coerceAtLeast(1.5f)
        drawLine(
            color = Color.White,
            start = Offset(size.width * .12f, size.height * .52f),
            end = Offset(size.width * .40f, size.height * .78f),
            strokeWidth = stroke,
            cap = androidx.compose.ui.graphics.StrokeCap.Square,
        )
        drawLine(
            color = Color.White,
            start = Offset(size.width * .40f, size.height * .78f),
            end = Offset(size.width * .88f, size.height * .20f),
            strokeWidth = stroke,
            cap = androidx.compose.ui.graphics.StrokeCap.Square,
        )
    }
}

@Composable
private fun StartCustomizationBar(
    selectedTiles: List<TileModel>,
    showResizeChoices: Boolean,
    onToggleResizeChoices: () -> Unit,
    onResize: (TileSize) -> Unit,
    onUnpin: () -> Unit,
    onUninstall: (() -> Unit)?,
    onCustomize: () -> Unit,
    liveTileEnabled: Boolean?,
    onToggleLiveTile: (() -> Unit)?,
    onCreateFolder: (() -> Unit)?,
    onStackWidgets: (() -> Unit)?,
    onRenameGroup: (() -> Unit)?,
    onMoveGroup: (() -> Unit)?,
    onCreateGroup: (() -> Unit)?,
    onDone: () -> Unit,
) {
    val singleTile = selectedTiles.singleOrNull()
    val commonSize = selectedTiles.map(TileModel::size).distinct().singleOrNull()
    val accent = StartPersonalization.wallpaperAccentColor
    val appBarColor = win81CustomizationBarColor(accent)
    val resizeMenuColor = win81ResizeFlyoutColor(appBarColor)

    // Windows 8.1 touch customization uses the bottom app bar even after Update 1; the desktop
    // mouse path gained a context menu, but a touch hold still shows this command surface.
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(appBarColor)
            .navigationBarsPadding()
            .height(92.dp),
    ) {
        val compact = maxWidth < 420.dp
        val commandWidth = if (compact) 66.dp else 80.dp
        val sidePadding = if (compact) 6.dp else 14.dp

        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = sidePadding),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 1.dp else 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StartCommandButton(
                label = "Unpin from Start",
                glyph = "unpin",
                commandWidth = commandWidth,
                compact = compact,
                onClick = onUnpin,
            )

            onUninstall?.let { uninstall ->
                StartCommandButton(
                    label = "Uninstall",
                    glyph = "uninstall",
                    commandWidth = commandWidth,
                    compact = compact,
                    onClick = uninstall,
                )
            }

            Box {
                StartCommandButton(
                    label = "Resize",
                    glyph = "resize",
                    commandWidth = commandWidth,
                    compact = compact,
                    onClick = onToggleResizeChoices,
                )

                DropdownMenu(
                    expanded = showResizeChoices,
                    onDismissRequest = {
                        if (showResizeChoices) onToggleResizeChoices()
                    },
                    offset = DpOffset(0.dp, (-6).dp),
                    modifier = Modifier
                        .width(if (compact) 132.dp else 150.dp)
                        .background(resizeMenuColor),
                    shape = RoundedCornerShape(0.dp),
                    containerColor = resizeMenuColor,
                    tonalElevation = 0.dp,
                    shadowElevation = 8.dp,
                ) {
                    listOf(
                        TileSize.LARGE,
                        TileSize.WIDE,
                        TileSize.MEDIUM,
                        TileSize.SMALL,
                    ).forEach { size ->
                        val selected = commonSize == size
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Box(
                                        modifier = Modifier.width(22.dp),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        if (selected) {
                                            Windows81SelectionCheck(Modifier.size(13.dp))
                                        }
                                    }
                                    Text(
                                        text = size.name.lowercase().replaceFirstChar { it.uppercase() },
                                        color = Color.White,
                                        style = WindowsTypography.bodyMedium.copy(
                                            fontSize = if (compact) 11.sp else 12.sp,
                                            fontWeight = FontWeight.Normal,
                                        ),
                                    )
                                }
                            },
                            onClick = { onResize(size) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (compact) 38.dp else 42.dp)
                                .background(
                                    if (selected) Color.White.copy(alpha = .12f) else Color.Transparent,
                                ),
                        )
                    }
                }
            }

            // Desktop Windows 8.1 organized Start into groups; tile folders
            // are an optional launcher extension, exposed only for a valid
            // multi-selection instead of changing the native drag gesture.
            onCreateFolder?.let { createFolder ->
                StartCommandButton(
                    label = "Create folder",
                    glyph = "folder",
                    commandWidth = commandWidth,
                    compact = compact,
                    onClick = createFolder,
                )
            }

            if (singleTile != null && onToggleLiveTile != null && liveTileEnabled != null) {
                StartCommandButton(
                    label = if (liveTileEnabled) "Turn live tile off" else "Turn live tile on",
                    glyph = "live_tile",
                    commandWidth = commandWidth,
                    compact = compact,
                    onClick = onToggleLiveTile,
                )
            }
        }

        // Windows 8.1 separates Customize from the tile-specific commands at the far right edge.
        val customizeAction = when {
            singleTile != null -> onCustomize
            onRenameGroup != null -> onRenameGroup
            else -> onDone
        }
        StartCommandButton(
            label = "Customize",
            glyph = "settings",
            commandWidth = commandWidth,
            compact = compact,
            onClick = customizeAction,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = sidePadding),
        )
    }
}

@Composable
private fun StartCommandButton(
    label: String,
    glyph: String,
    commandWidth: androidx.compose.ui.unit.Dp,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .width(commandWidth)
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 35.dp else 40.dp)
                .border(if (compact) 1.6.dp else 2.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            MetroIcon(
                glyph = glyph,
                color = Color.White,
                size = if (compact) 17.dp else 19.dp,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = WindowsTypography.labelSmall.copy(
                fontSize = if (compact) 7.5.sp else 9.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = Color.White,
            maxLines = 2,
            softWrap = true,
        )
    }
}

private fun win81CustomizationBarColor(accent: Color): Color {
    val luminance = .2126f * accent.red + .7152f * accent.green + .0722f * accent.blue
    val factor = if (luminance > .72f) .62f else if (luminance > .50f) .78f else 1f
    return Color(
        red = (accent.red * factor).coerceIn(0f, 1f),
        green = (accent.green * factor).coerceIn(0f, 1f),
        blue = (accent.blue * factor).coerceIn(0f, 1f),
        alpha = 1f,
    )
}

private fun win81ResizeFlyoutColor(appBar: Color): Color =
    Color(
        red = (appBar.red * .78f).coerceIn(0f, 1f),
        green = (appBar.green * .78f).coerceIn(0f, 1f),
        blue = (appBar.blue * .78f).coerceIn(0f, 1f),
        alpha = 1f,
    )

@Composable
private fun StartSpatialSemanticZoom(
    bands: List<StartTileBand>,
    appsRepository: AppsRepository,
    cellDp: Float,
    gridGapDp: Float,
    bandWidthDp: Float,
    bandHeightDp: Float,
    groupLabelHeightDp: Float,
    bandItemWidthsPx: List<Float>,
    listState: LazyListState,
    progress: Float,
    tilePictureMode: Boolean,
    tileWallpaperStyle: Int,
    onBandClick: (Int) -> Unit,
    onOutsideClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val groupedBands = remember(bands) {
        val groups = mutableListOf<SemanticStartGroup>()
        var index = 0
        while (index < bands.size) {
            val first = index
            val groupId = bands[index].groupId
            val group = mutableListOf<StartTileBand>()
            while (index < bands.size && bands[index].groupId == groupId) {
                group += bands[index]
                index++
            }
            groups += SemanticStartGroup(firstBandIndex = first, bands = group)
        }
        groups
    }

    BoxWithConstraints(modifier) {
        if (groupedBands.isEmpty() || bandItemWidthsPx.size != bands.size) {
            return@BoxWithConstraints
        }

        val density = LocalDensity.current
        val p = progress.coerceIn(0f, 1f)
        val viewportWidthPx = with(density) { maxWidth.toPx() }
        val viewportHeightPx = with(density) { maxHeight.toPx() }
        val contentPaddingPx = with(density) { 24.dp.toPx() }
        val horizontalPaddingPx = with(density) { 20.dp.toPx() }
        val verticalPaddingPx = with(density) { 18.dp.toPx() }
        val labelHeightPx = with(density) { 24.dp.toPx() }
        val sourceLabelHeightPx = with(density) { groupLabelHeightDp.dp.toPx() }
        val cellPx = with(density) { cellDp.dp.toPx() }
        val gapPx = with(density) { gridGapDp.dp.toPx() }
        val bandWidthPx = with(density) { bandWidthDp.dp.toPx() }
        val bandHeightPx = with(density) { bandHeightDp.dp.toPx() }
        val withinGroupPx = with(density) { START_WITHIN_GROUP_SPACING_DP.dp.toPx() }
        val desiredGroupGapPx = with(density) { 24.dp.toPx() }
        val stepPx = cellPx + gapPx

        // Empty semantic-zoom space is a cancel target. Keep it behind the actual group hitboxes
        // so tapping a miniature group still selects that group, while tapping anywhere else
        // returns to the exact detailed Start scroll position captured before zoom-out.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(-1f)
                .pointerInput(p >= 0.985f) {
                    if (p >= 0.985f) {
                        detectTapGestures(onTap = { onOutsideClick() })
                    }
                },
        )

        // Keep gaps visible but never allow a large number of groups to force the overview
        // wider than the viewport. At most ~18% of the viewport is reserved for all gaps.
        val groupGapPx = if (groupedBands.size <= 1) {
            0f
        } else {
            minOf(
                desiredGroupGapPx,
                viewportWidthPx * 0.18f / (groupedBands.size - 1),
            )
        }

        val sourceGroupWidthsPx = groupedBands.map { group ->
            group.bands.size * bandWidthPx +
                (group.bands.size - 1).coerceAtLeast(0) * withinGroupPx
        }
        val sumSourceGroupWidthsPx = sourceGroupWidthsPx.sum().coerceAtLeast(1f)
        val availableGroupWidthPx = (
            viewportWidthPx -
                horizontalPaddingPx * 2f -
                groupGapPx * (groupedBands.size - 1).coerceAtLeast(0)
            ).coerceAtLeast(1f)
        val availableTileHeightPx = (
            viewportHeightPx - verticalPaddingPx * 2f - labelHeightPx
            ).coerceAtLeast(1f)
        val semanticScale = minOf(
            availableGroupWidthPx / sumSourceGroupWidthsPx,
            availableTileHeightPx / bandHeightPx.coerceAtLeast(1f),
            0.62f,
        ).coerceAtLeast(0.02f)

        val targetGroupWidthsPx = sourceGroupWidthsPx.map { it * semanticScale }
        val targetTotalWidthPx =
            targetGroupWidthsPx.sum() +
                groupGapPx * (groupedBands.size - 1).coerceAtLeast(0)
        val targetStartXPx = maxOf(
            horizontalPaddingPx,
            (viewportWidthPx - targetTotalWidthPx) / 2f,
        )
        val targetGroupHeightPx = labelHeightPx + bandHeightPx * semanticScale
        val targetGroupTopPx = maxOf(
            verticalPaddingPx,
            (viewportHeightPx - targetGroupHeightPx) / 2f,
        )
        val targetTileTopPx = targetGroupTopPx + labelHeightPx

        val scrollPx = absoluteStartScrollPx(
            itemWidthsPx = bandItemWidthsPx,
            firstVisibleItemIndex = listState.firstVisibleItemIndex,
            firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset,
        )

        val bandWorldStartsPx = remember(bandItemWidthsPx) {
            val starts = FloatArray(bandItemWidthsPx.size)
            var cumulative = 0f
            bandItemWidthsPx.forEachIndexed { index, width ->
                starts[index] = cumulative
                cumulative += width
            }
            starts
        }

        var targetGroupLeftPx = targetStartXPx
        groupedBands.forEachIndexed { groupIndex, group ->
            val targetGroupWidthPx = targetGroupWidthsPx[groupIndex]
            val groupName = group.bands.first().groupName.trim()
            val groupTargetLeftSnapshot = targetGroupLeftPx

            group.bands.forEachIndexed { localBandIndex, band ->
                val bandIndex = group.firstBandIndex + localBandIndex
                val previousBand = bands.getOrNull(bandIndex - 1)
                val startsNewGroup =
                    previousBand != null && previousBand.groupId != band.groupId
                val leadingDp = when {
                    bandIndex == 0 -> 0f
                    startsNewGroup -> START_GROUP_GUTTER_DP
                    else -> START_WITHIN_GROUP_SPACING_DP
                }
                val leadingPx = with(density) { leadingDp.dp.toPx() }

                val sourceBandLeftPx =
                    contentPaddingPx + bandWorldStartsPx[bandIndex] + leadingPx - scrollPx
                val targetBandLeftPx =
                    groupTargetLeftSnapshot +
                        localBandIndex * (bandWidthPx + withinGroupPx) * semanticScale

                band.tiles.forEach { placed ->
                    key("semantic:${placed.tile.id}") {
                        val tile = placed.tile
                        val sourceLeftPx =
                            sourceBandLeftPx + placed.column * stepPx
                        val sourceTopPx =
                            sourceLabelHeightPx + placed.row * stepPx
                        val sourceWidthPx =
                            placed.columns * cellPx +
                                (placed.columns - 1).coerceAtLeast(0) * gapPx
                        val sourceHeightPx =
                            placed.rows * cellPx +
                                (placed.rows - 1).coerceAtLeast(0) * gapPx

                        val targetLeftPx =
                            targetBandLeftPx +
                                placed.column * stepPx * semanticScale
                        val targetTopPx =
                            targetTileTopPx +
                                placed.row * stepPx * semanticScale

                        val leftPx = sourceLeftPx + (targetLeftPx - sourceLeftPx) * p
                        val topPx = sourceTopPx + (targetTopPx - sourceTopPx) * p
                        val scale = 1f + (semanticScale - 1f) * p
                        val appIcon = tile.packageName?.let {
                            rememberStartAppIcon(appsRepository, it)
                        }

                        Box(
                            modifier = Modifier
                                .offset {
                                    androidx.compose.ui.unit.IntOffset(
                                        leftPx.roundToInt(),
                                        topPx.roundToInt(),
                                    )
                                }
                                .size(
                                    with(density) { sourceWidthPx.toDp() },
                                    with(density) { sourceHeightPx.toDp() },
                                )
                                .graphicsLayer {
                                    transformOrigin = TransformOrigin(0f, 0f)
                                    scaleX = scale
                                    scaleY = scale
                                    clip = true
                                },
                        ) {
                            WindowsTileFace(
                                tile = tile,
                                appIcon = appIcon,
                                modifier = Modifier.fillMaxSize(),
                                backgroundContent = if (tilePictureMode) {
                                    { PhoneTilePicture(Modifier.fillMaxSize(), tileWallpaperStyle,
                                        0f, 0f, 1f, 1f, redrawSignal = { progress; Unit }) }
                                } else null,
                            )
                        }
                    }
                }
            }

            if (groupName.isNotBlank()) {
                Text(
                    text = groupName,
                    color = Color.White.copy(alpha = p),
                    style = WindowsTypography.bodyMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    maxLines = 1,
                    modifier = Modifier
                        .offset {
                            androidx.compose.ui.unit.IntOffset(
                                groupTargetLeftSnapshot.roundToInt(),
                                targetGroupTopPx.roundToInt(),
                            )
                        }
                        .width(with(density) { targetGroupWidthPx.toDp() })
                        .height(with(density) { labelHeightPx.toDp() })
                        .graphicsLayer { alpha = p },
                )
            }

            Box(
                modifier = Modifier
                    .offset {
                        androidx.compose.ui.unit.IntOffset(
                            groupTargetLeftSnapshot.roundToInt(),
                            targetGroupTopPx.roundToInt(),
                        )
                    }
                    .size(
                        with(density) { targetGroupWidthPx.toDp() },
                        with(density) { targetGroupHeightPx.toDp() },
                    )
                    .zIndex(2f)
                    .clickable(
                        enabled = p >= 0.985f,
                        onClick = { onBandClick(group.firstBandIndex) },
                    )
                    .semantics {
                        contentDescription = if (groupName.isNotBlank()) {
                            "Open $groupName group"
                        } else {
                            "Open Start group ${groupIndex + 1}"
                        }
                    },
            )

            targetGroupLeftPx += targetGroupWidthPx + groupGapPx
        }
    }
}

