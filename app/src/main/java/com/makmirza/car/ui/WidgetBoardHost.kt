package com.makmirza.car.ui
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import com.makmirza.car.data.WidgetGridCell
import com.makmirza.car.data.WidgetGridStore
import kotlin.math.abs
import kotlin.math.roundToInt

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.makmirza.car.data.CockpitPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class CarWidgetController(private val context: Context) {
    companion object {
        private const val HOST_ID = 2026
        private const val PREF_FILE = "makmirza_car2_widgets"
        private const val KEY_IDS_P2 = "bound_ids"
        private const val KEY_IDS_P3 = "bound_ids_p3"
    }

    val manager: AppWidgetManager = AppWidgetManager.getInstance(context)
    val host: AppWidgetHost = AppWidgetHost(context, HOST_ID)
    private val prefs = context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)

    private val _page2Ids = MutableStateFlow(loadIds(KEY_IDS_P2))
    val page2Ids: StateFlow<List<Int>> = _page2Ids

    private val _page3Ids = MutableStateFlow(loadIds(KEY_IDS_P3))
    val page3Ids: StateFlow<List<Int>> = _page3Ids

    private var pendingBindId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingProvider: AppWidgetProviderInfo? = null
    private var pendingPageSlot: Int = 0

    fun start() {
        try { host.startListening() } catch (_: Throwable) { }
    }

    fun stop() {
        try { host.stopListening() } catch (_: Throwable) { }
    }

    fun findGoogleCalendarProvider(): AppWidgetProviderInfo? {
        val all = manager.installedProviders
        return all.firstOrNull { it.provider.packageName == "com.google.android.calendar" && it.provider.className.contains("Month", true) }
            ?: all.firstOrNull { it.provider.packageName == "com.google.android.calendar" }
            ?: all.firstOrNull { it.provider.packageName.contains("calendar", true) }
    }

    fun installedProviders(): List<AppWidgetProviderInfo> {
        return manager.installedProviders.sortedBy { it.loadLabel(context.packageManager).toString() }
    }

    fun requestAddProvider(
        pageSlot: Int,
        provider: AppWidgetProviderInfo,
        launchBindIntent: (Intent) -> Unit,
        launchConfigIntent: (Intent) -> Unit
    ) {
        val id = host.allocateAppWidgetId()
        val allowed = manager.bindAppWidgetIdIfAllowed(id, provider.provider)
        if (allowed) {
            completeBinding(pageSlot, id, provider, launchConfigIntent)
        } else {
            pendingBindId = id
            pendingProvider = provider
            pendingPageSlot = pageSlot
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
            }
            launchBindIntent(intent)
        }
    }

    fun onBindResult(resultCode: Int, launchConfigIntent: (Intent) -> Unit) {
        val id = pendingBindId
        val prov = pendingProvider
        val slot = pendingPageSlot
        pendingBindId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingProvider = null
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID || prov == null) return
        if (resultCode == Activity.RESULT_OK) {
            completeBinding(slot, id, prov, launchConfigIntent)
        } else {
            host.deleteAppWidgetId(id)
        }
    }

    private fun completeBinding(
        pageSlot: Int,
        id: Int,
        provider: AppWidgetProviderInfo,
        launchConfigIntent: (Intent) -> Unit
    ) {
        addId(pageSlot, id)
        if (provider.configure != null) {
            try {
                val cfg = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = provider.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                }
                launchConfigIntent(cfg)
            } catch (_: Throwable) { }
        }
    }

    fun removeWidget(pageSlot: Int, id: Int) {
        try { host.deleteAppWidgetId(id) } catch (_: Throwable) { }
        val flow = if (pageSlot == 0) _page2Ids else _page3Ids
        val key = if (pageSlot == 0) KEY_IDS_P2 else KEY_IDS_P3
        val updated = flow.value.filterNot { it == id }
        saveIds(key, updated)
        flow.value = updated
    }

    private fun addId(pageSlot: Int, id: Int) {
        val flow = if (pageSlot == 0) _page2Ids else _page3Ids
        val key = if (pageSlot == 0) KEY_IDS_P2 else KEY_IDS_P3
        if (flow.value.contains(id)) return
        val updated = flow.value + id
        saveIds(key, updated)
        flow.value = updated
    }

    private fun loadIds(key: String): List<Int> {
        val raw = prefs.getString(key, "") ?: ""
        return raw.split(",").mapNotNull { it.trim().toIntOrNull() }.filter {
            manager.getAppWidgetInfo(it) != null
        }
    }

    private fun saveIds(key: String, ids: List<Int>) {
        prefs.edit().putString(key, ids.joinToString(",")).apply()
    }
}

@Composable
fun NativeWidgetsBoardPage(
    pageSlot: Int,
    prefs: CockpitPrefs,
    accent: Color,
    controller: CarWidgetController,
    widgetIds: List<Int>,
    editLayoutMode: Boolean = false,
    splitRatio: Float = 0.50f,
    onUpdateSplit: (Float) -> Unit = {},
    onRequestAddProvider: (Int, AppWidgetProviderInfo) -> Unit
) {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    val isAr = prefs.isArabic
    val widgetMgr = remember { AppWidgetManager.getInstance(ctx.applicationContext) }
    val gridStore = remember { WidgetGridStore(ctx.applicationContext) }

    var gridMap by remember(pageSlot, widgetIds) {
        mutableStateOf(gridStore.loadForWidgets(pageSlot, widgetIds))
    }
    var activeWidgetMenuId by remember { mutableStateOf<Int?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    fun updateCell(updated: WidgetGridCell) {
        val next = gridMap.toMutableMap()
        next[updated.widgetId] = updated
        gridMap = next
        gridStore.save(pageSlot, next)
    }

    fun deleteWidget(id: Int) {
        gridMap = gridStore.remove(pageSlot, id, gridMap)
        if (activeWidgetMenuId == id) activeWidgetMenuId = null
        controller.removeWidget(pageSlot, id)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Compact Top Action Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isAr) {
                    "لوحة الويدجت الحرة (8×4) — اضغط مطولاً على أي ويدجت للتكبير أو التصغير أو الحذف"
                } else {
                    "Free Widget Grid (8x4) — Long-press any widget to Resize, Move or Remove"
                },
                color = CockpitColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isAr) "إضافة ويدجت" else "Add Widget",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 8x4 Free-Grid Canvas
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0x18000000))
                .border(
                    1.dp,
                    if (editLayoutMode) accent.copy(alpha = 0.65f) else Color(0x22FFFFFF),
                    RoundedCornerShape(20.dp)
                )
                .padding(6.dp)
        ) {
            val cols = WidgetGridStore.GRID_COLS
            val rows = WidgetGridStore.GRID_ROWS
            val cellW = maxWidth / cols
            val cellH = maxHeight / rows
            val cellWPx = with(density) { cellW.toPx().coerceAtLeast(32f) }
            val cellHPx = with(density) { cellH.toPx().coerceAtLeast(32f) }

            // Subtle grid guides during Edit Layout mode or when empty
            if (editLayoutMode || widgetIds.isEmpty()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    repeat(rows) {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            repeat(cols) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.dp, Color(0x1EFFFFFF), RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    }
                }
            }

            if (widgetIds.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Widgets,
                        contentDescription = null,
                        tint = accent.copy(alpha = 0.75f),
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = if (isAr) "أضف التقويم أو ويدجت makmirzaAddon وتحكّم بحجم ومكان كل ويدجت بحرية" else "Add Calendar or makmirzaAddon widgets and resize/place them freely",
                        color = CockpitColors.TextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            widgetIds.forEach { id ->
                val cell = gridMap[id] ?: WidgetGridCell(id, 0, 0, 3, 2)
                val info = remember(id) { widgetMgr.getAppWidgetInfo(id) }
                if (info != null) {
                    val wDp = (cellW * cell.colSpan - 6.dp).coerceAtLeast(64.dp)
                    val hDp = (cellH * cell.rowSpan - 6.dp).coerceAtLeast(56.dp)
                    var dragAccumX by remember(id, cell.colSpan) { mutableStateOf(0f) }
                    var dragAccumY by remember(id, cell.rowSpan) { mutableStateOf(0f) }

                    Box(
                        modifier = Modifier
                            .offset(x = cellW * cell.col + 3.dp, y = cellH * cell.row + 3.dp)
                            .width(wDp)
                            .height(hDp)
                            .glassCard(
                                16.dp,
                                prefs.glassAlpha,
                                if (editLayoutMode) accent.copy(alpha = 0.78f) else Color(0x32FFFFFF)
                            )
                            .clip(RoundedCornerShape(16.dp))
                    ) {
                        AndroidView(
                            factory = { viewCtx ->
                                LongPressWidgetFrame(
                                    context = viewCtx,
                                    onLongPressTriggered = { activeWidgetMenuId = id }
                                ).apply {
                                    val hostView = controller.host.createView(viewCtx.applicationContext, id, info)
                                    hostView.setAppWidget(id, info)
                                    addView(
                                        hostView,
                                        FrameLayout.LayoutParams(
                                            FrameLayout.LayoutParams.MATCH_PARENT,
                                            FrameLayout.LayoutParams.MATCH_PARENT
                                        )
                                    )
                                }
                            },
                            update = { frame ->
                                val hv = frame.getChildAt(0) as? android.appwidget.AppWidgetHostView
                                if (hv != null) {
                                    val wi = wDp.value.roundToInt().coerceAtLeast(60)
                                    val hi = hDp.value.roundToInt().coerceAtLeast(50)
                                    val opts = Bundle().apply {
                                        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, wi)
                                        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, wi)
                                        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, hi)
                                        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, hi)
                                    }
                                    try {
                                        hv.updateAppWidgetOptions(opts)
                                    } catch (_: Throwable) { }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        if (editLayoutMode) {
                            // Top-right quick Controls: Configure/Move + Delete
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xDD0B111E))
                                        .border(1.dp, accent, CircleShape)
                                        .clickable { activeWidgetMenuId = id },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.OpenWith, contentDescription = "Resize / Move", tint = accent, modifier = Modifier.size(16.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xDD7F1D1D))
                                        .border(1.dp, Color(0xFFF87171), CircleShape)
                                        .clickable { deleteWidget(id) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove Widget", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }

                            // Bottom-right draggable resize corner handle
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(topStart = 12.dp, bottomEnd = 16.dp))
                                    .background(accent.copy(alpha = 0.92f))
                                    .pointerInput(id, cell.col, cell.row, cell.colSpan, cell.rowSpan, cellWPx, cellHPx) {
                                        detectDragGestures(
                                            onDragStart = {
                                                dragAccumX = 0f
                                                dragAccumY = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragAccumX += dragAmount.x
                                                dragAccumY += dragAmount.y
                                                var newCs = cell.colSpan
                                                var newRs = cell.rowSpan
                                                if (abs(dragAccumX) >= cellWPx * 0.55f) {
                                                    val stepX = if (dragAccumX > 0) 1 else -1
                                                    newCs = (cell.colSpan + stepX).coerceIn(1, cols - cell.col)
                                                    dragAccumX = 0f
                                                }
                                                if (abs(dragAccumY) >= cellHPx * 0.55f) {
                                                    val stepY = if (dragAccumY > 0) 1 else -1
                                                    newRs = (cell.rowSpan + stepY).coerceIn(1, rows - cell.row)
                                                    dragAccumY = 0f
                                                }
                                                if (newCs != cell.colSpan || newRs != cell.rowSpan) {
                                                    updateCell(cell.copy(colSpan = newCs, rowSpan = newRs))
                                                }
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${cell.colSpan}×${cell.rowSpan}",
                                    color = Color.Black,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Long-Press Resize / Move / Remove Dialog
    val menuId = activeWidgetMenuId
    if (menuId != null) {
        val cell = gridMap[menuId]
        val info = remember(menuId) { widgetMgr.getAppWidgetInfo(menuId) }
        if (cell != null) {
            val label = try { info?.loadLabel(ctx.packageManager)?.toString() } catch (_: Throwable) { null }
                ?: (if (isAr) "ويدجت" else "Widget")

            AlertDialog(
                onDismissRequest = { activeWidgetMenuId = null },
                containerColor = Color(0xFF111827),
                titleContentColor = CockpitColors.TextPrimary,
                title = {
                    Text(
                        text = "$label  (${cell.colSpan}×${cell.rowSpan})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Width Stepper
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(if (isAr) "العرض (أعمدة من 8)" else "Width (cols of 8)", color = CockpitColors.TextSecondary, fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(onClick = {
                                    val next = (cell.colSpan - 1).coerceAtLeast(1)
                                    updateCell(cell.copy(colSpan = next))
                                }) { Icon(Icons.Rounded.Remove, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp)) }
                                Text("${cell.colSpan}", color = CockpitColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Black)
                                OutlinedButton(onClick = {
                                    val next = (cell.colSpan + 1).coerceAtMost(WidgetGridStore.GRID_COLS)
                                    val adjCol = cell.col.coerceAtMost(WidgetGridStore.GRID_COLS - next)
                                    updateCell(cell.copy(col = adjCol, colSpan = next))
                                }) { Icon(Icons.Rounded.Add, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp)) }
                            }
                        }

                        // Height Stepper
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(if (isAr) "الارتفاع (صفوف من 4)" else "Height (rows of 4)", color = CockpitColors.TextSecondary, fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(onClick = {
                                    val next = (cell.rowSpan - 1).coerceAtLeast(1)
                                    updateCell(cell.copy(rowSpan = next))
                                }) { Icon(Icons.Rounded.Remove, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp)) }
                                Text("${cell.rowSpan}", color = CockpitColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Black)
                                OutlinedButton(onClick = {
                                    val next = (cell.rowSpan + 1).coerceAtMost(WidgetGridStore.GRID_ROWS)
                                    val adjRow = cell.row.coerceAtMost(WidgetGridStore.GRID_ROWS - next)
                                    updateCell(cell.copy(row = adjRow, rowSpan = next))
                                }) { Icon(Icons.Rounded.Add, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp)) }
                            }
                        }

                        // Move Position D-Pad
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(if (isAr) "الموقع (${cell.col + 1}, ${cell.row + 1})" else "Position (${cell.col + 1}, ${cell.row + 1})", color = CockpitColors.TextSecondary, fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(onClick = {
                                    updateCell(cell.copy(col = (cell.col - 1).coerceAtLeast(0)))
                                }) { Icon(Icons.Rounded.KeyboardArrowLeft, contentDescription = "Left", tint = CockpitColors.Sky, modifier = Modifier.size(18.dp)) }
                                OutlinedButton(onClick = {
                                    updateCell(cell.copy(row = (cell.row - 1).coerceAtLeast(0)))
                                }) { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Up", tint = CockpitColors.Sky, modifier = Modifier.size(18.dp)) }
                                OutlinedButton(onClick = {
                                    updateCell(cell.copy(row = (cell.row + 1).coerceAtMost(WidgetGridStore.GRID_ROWS - cell.rowSpan)))
                                }) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Down", tint = CockpitColors.Sky, modifier = Modifier.size(18.dp)) }
                                OutlinedButton(onClick = {
                                    updateCell(cell.copy(col = (cell.col + 1).coerceAtMost(WidgetGridStore.GRID_COLS - cell.colSpan)))
                                }) { Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = "Right", tint = CockpitColors.Sky, modifier = Modifier.size(18.dp)) }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { activeWidgetMenuId = null },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
                    ) {
                        Text(if (isAr) "تم" else "Done", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    Button(
                        onClick = { deleteWidget(menuId) },
                        colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.Crimson, contentColor = Color.White)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "حذف الويدجت" else "Remove Widget", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    }

    if (showAddDialog) {
        val providers = remember {
            try {
                widgetMgr.installedProviders.sortedBy {
                    try { it.loadLabel(ctx.packageManager).toString().lowercase() } catch (_: Throwable) { "" }
                }
            } catch (_: Throwable) { emptyList() }
        }
        var search by remember { mutableStateOf("") }
        val filtered = remember(providers, search) {
            if (search.isBlank()) providers else providers.filter { p ->
                val l = try { p.loadLabel(ctx.packageManager).toString() } catch (_: Throwable) { "" }
                l.contains(search, ignoreCase = true) || p.provider.packageName.contains(search, ignoreCase = true)
            }
        }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = Color(0xFF111827),
            titleContentColor = CockpitColors.TextPrimary,
            title = { Text(if (isAr) "اختر ويدجت لإضافته" else "Select Widget to Add", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text(if (isAr) "ابحث (مثال: Calendar أو makmirza)..." else "Search (e.g., Calendar or makmirza)...") },
                        singleLine = true,
                        colors = cockpitTextFieldColors(accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                    androidx.compose.foundation.lazy.LazyColumn(
                        modifier = Modifier.height(280.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered.size) { idx ->
                            val p = filtered[idx]
                            val lbl = try { p.loadLabel(ctx.packageManager).toString() } catch (_: Throwable) { p.provider.className }
                            val pkg = p.provider.packageName
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x1CFFFFFF))
                                    .clickable {
                                        showAddDialog = false
                                        onRequestAddProvider(pageSlot, p)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(lbl, color = CockpitColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text(pkg, color = CockpitColors.TextMuted, fontSize = 10.5.sp, maxLines = 1)
                                }
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(if (isAr) "إغلاق" else "Close", color = accent)
                }
            }
        )
    }
}

private class LongPressWidgetFrame(
    context: android.content.Context,
    private val onLongPressTriggered: () -> Unit
) : FrameLayout(context) {
    private val handler = Handler(Looper.getMainLooper())
    private var downX = 0f
    private var downY = 0f
    private var triggered = false
    private val touchSlopPx = 22f * context.resources.displayMetrics.density

    private val longPressTask = Runnable {
        triggered = true
        try { performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) } catch (_: Throwable) { }
        val cancelEv = MotionEvent.obtain(0L, 0L, MotionEvent.ACTION_CANCEL, 0f, 0f, 0)
        super.dispatchTouchEvent(cancelEv)
        cancelEv.recycle()
        onLongPressTriggered()
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                triggered = false
                downX = ev.x
                downY = ev.y
                handler.removeCallbacks(longPressTask)
                handler.postDelayed(longPressTask, 550L)
            }
            MotionEvent.ACTION_MOVE -> {
                if (abs(ev.x - downX) > touchSlopPx || abs(ev.y - downY) > touchSlopPx) {
                    handler.removeCallbacks(longPressTask)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressTask)
                if (triggered) return true
            }
        }
        return if (triggered) true else super.dispatchTouchEvent(ev)
    }
}

