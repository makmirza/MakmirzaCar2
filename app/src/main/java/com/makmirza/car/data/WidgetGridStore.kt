package com.makmirza.car.data

import android.content.Context
import org.json.JSONObject

data class WidgetGridCell(
    val widgetId: Int,
    val col: Int,
    val row: Int,
    val colSpan: Int,
    val rowSpan: Int
)

class WidgetGridStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("makmirza_widget_grid_v2", Context.MODE_PRIVATE)

    companion object {
        const val GRID_COLS = 8
        const val GRID_ROWS = 4
    }

    fun loadForWidgets(pageSlot: Int, widgetIds: List<Int>): Map<Int, WidgetGridCell> {
        val raw = prefs.getString("page_$pageSlot", null)
        val saved = mutableMapOf<Int, WidgetGridCell>()
        if (!raw.isNullOrBlank()) {
            try {
                val root = JSONObject(raw)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val id = k.toIntOrNull() ?: continue
                    val o = root.getJSONObject(k)
                    val cs = o.optInt("cs", 3).coerceIn(1, GRID_COLS)
                    val rs = o.optInt("rs", 2).coerceIn(1, GRID_ROWS)
                    val c = o.optInt("c", 0).coerceIn(0, GRID_COLS - cs)
                    val r = o.optInt("r", 0).coerceIn(0, GRID_ROWS - rs)
                    saved[id] = WidgetGridCell(id, c, r, cs, rs)
                }
            } catch (_: Throwable) { }
        }

        val active = linkedMapOf<Int, WidgetGridCell>()
        for (id in widgetIds) {
            val existing = saved[id]
            if (existing != null) {
                active[id] = existing
            }
        }
        var changed = active.size != saved.size
        for (id in widgetIds) {
            if (!active.containsKey(id)) {
                val placed = findFreeCell(active.values, defaultCols = 3, defaultRows = 2)
                active[id] = placed.copy(widgetId = id)
                changed = true
            }
        }
        if (changed) save(pageSlot, active)
        return active
    }

    fun save(pageSlot: Int, map: Map<Int, WidgetGridCell>) {
        val root = JSONObject()
        for ((id, cell) in map) {
            root.put(
                id.toString(),
                JSONObject()
                    .put("c", cell.col)
                    .put("r", cell.row)
                    .put("cs", cell.colSpan)
                    .put("rs", cell.rowSpan)
            )
        }
        prefs.edit().putString("page_$pageSlot", root.toString()).apply()
    }

    fun remove(pageSlot: Int, widgetId: Int, current: Map<Int, WidgetGridCell>): Map<Int, WidgetGridCell> {
        val updated = current.filterKeys { it != widgetId }
        save(pageSlot, updated)
        return updated
    }

    private fun findFreeCell(existing: Collection<WidgetGridCell>, defaultCols: Int, defaultRows: Int): WidgetGridCell {
        val sizesToTry = listOf(defaultCols to defaultRows, 2 to 2, 2 to 1, 1 to 1)
        for ((cs, rs) in sizesToTry) {
            for (r in 0..(GRID_ROWS - rs)) {
                for (c in 0..(GRID_COLS - cs)) {
                    val candidate = WidgetGridCell(-1, c, r, cs, rs)
                    if (existing.none { overlaps(it, candidate) }) {
                        return candidate
                    }
                }
            }
        }
        return WidgetGridCell(-1, 0, 0, 2, 2)
    }

    private fun overlaps(a: WidgetGridCell, b: WidgetGridCell): Boolean {
        val xOverlap = a.col < b.col + b.colSpan && b.col < a.col + a.colSpan
        val yOverlap = a.row < b.row + b.rowSpan && b.row < a.row + a.rowSpan
        return xOverlap && yOverlap
    }
}
