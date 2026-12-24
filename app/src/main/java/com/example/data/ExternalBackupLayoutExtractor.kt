package com.example.data

import android.database.sqlite.SQLiteDatabase
import android.util.Xml
import com.example.model.AppInfo
import com.example.model.HomeAppItem
import com.example.model.HomeFolderItem
import com.example.model.HomeItem
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader

/**
 * Extracts desktop icons and folders (with page/screen & grid positions) from:
 * - SQLite databases (`favorites` table used by Lawnchair, Launcher3, and Nova Launcher,
 *   plus Smart Launcher custom tables when present)
 * - JSON layouts (Fixel, Smart Launcher `.slbk`, Lawnchair, and Nova exports)
 * - XML backups containing embedded `<folder>`, `<favorite>`, `<app>`, or JSON layout strings
 */
internal object ExternalBackupLayoutExtractor {

    private data class RawLayoutEntry(
        val isFolder: Boolean,
        val title: String,
        val page: Int,
        val cellX: Int?,
        val cellY: Int?,
        val cellIndex: Int?,
        val componentKey: String? = null,
        val folderAppKeys: List<String> = emptyList()
    )

    data class SqliteLayoutExtract(
        val dockKeys: List<String> = emptyList(),
        val homeItems: List<HomeItem> = emptyList()
    )

    fun extractFromSqliteDatabase(
        db: SQLiteDatabase,
        tables: Set<String>,
        installedApps: List<AppInfo>,
        gridCols: Int,
        gridRows: Int,
        matchApp: (String, List<AppInfo>) -> AppInfo?
    ): SqliteLayoutExtract {
        if (installedApps.isEmpty()) return SqliteLayoutExtract()

        val dockKeys = mutableListOf<String>()
        val rawEntries = mutableListOf<RawLayoutEntry>()

        // 1. Standard Launcher3 / Lawnchair / Nova `favorites` table
        if ("favorites" in tables) {
            val cols = readTableColumns(db, "favorites")
            val idCol = pickColumn(cols, "_id", "id")
            val titleCol = pickColumn(cols, "title", "name", "label")
            val intentCol = pickColumn(cols, "intent", "uri", "component", "package", "packageName")
            val containerCol = pickColumn(cols, "container", "parent", "folder_id")
            val screenCol = pickColumn(cols, "screen", "page", "screen_id")
            val cellXCol = pickColumn(cols, "cellX", "x", "col", "column")
            val cellYCol = pickColumn(cols, "cellY", "y", "row")
            val itemTypeCol = pickColumn(cols, "itemType", "type", "item_type")

            if (intentCol != null || itemTypeCol != null) {
                val selectCols = listOfNotNull(
                    idCol,
                    titleCol,
                    intentCol,
                    containerCol,
                    screenCol,
                    cellXCol,
                    cellYCol,
                    itemTypeCol
                ).distinct()

                val foldersById = LinkedHashMap<Long, RawLayoutEntry>()
                val folderChildren = LinkedHashMap<Long, MutableList<Pair<Int, String>>>()
                val dockPairs = mutableListOf<Pair<Int, String>>()

                runCatching {
                    db.rawQuery("SELECT ${selectCols.joinToString(", ")} FROM favorites", null).use { c ->
                        fun colIdx(name: String?): Int = if (name == null) -1 else c.getColumnIndex(name)
                        val iId = colIdx(idCol)
                        val iTitle = colIdx(titleCol)
                        val iIntent = colIdx(intentCol)
                        val iContainer = colIdx(containerCol)
                        val iScreen = colIdx(screenCol)
                        val iCellX = colIdx(cellXCol)
                        val iCellY = colIdx(cellYCol)
                        val iType = colIdx(itemTypeCol)

                        while (c.moveToNext()) {
                            val rowId = if (iId >= 0 && !c.isNull(iId)) c.getLong(iId) else -1L
                            val title = if (iTitle >= 0 && !c.isNull(iTitle)) c.getString(iTitle).orEmpty().trim() else ""
                            val intentStr = if (iIntent >= 0 && !c.isNull(iIntent)) c.getString(iIntent).orEmpty() else ""
                            val container = if (iContainer >= 0 && !c.isNull(iContainer)) c.getLong(iContainer) else -100L
                            val screen = if (iScreen >= 0 && !c.isNull(iScreen)) c.getInt(iScreen) else 0
                            val cellX = if (iCellX >= 0 && !c.isNull(iCellX)) c.getInt(iCellX) else null
                            val cellY = if (iCellY >= 0 && !c.isNull(iCellY)) c.getInt(iCellY) else null
                            val rawType = if (iType >= 0 && !c.isNull(iType)) c.getString(iType).orEmpty().trim() else "0"
                            val isFolder = rawType == "2" || rawType.equals("folder", ignoreCase = true)
                            val isWidget = rawType == "4" || rawType == "5" || rawType.equals("widget", ignoreCase = true)

                            if (isWidget) continue

                            if (isFolder && rowId >= 0L) {
                                // Track desktop/hotseat folders (container == -100 or -101)
                                if (container == -100L || container == -101L) {
                                    foldersById[rowId] = RawLayoutEntry(
                                        isFolder = true,
                                        title = title.ifBlank { "Folder" },
                                        page = screen.coerceAtLeast(0),
                                        cellX = cellX,
                                        cellY = cellY,
                                        cellIndex = null
                                    )
                                }
                            } else {
                                val matched = matchApp(intentStr, installedApps) ?: continue
                                when {
                                    container == -101L -> {
                                        val order = (screen.coerceAtLeast(0) * 100) + (cellX ?: dockPairs.size)
                                        dockPairs.add(order to matched.componentKey)
                                    }
                                    container > 0L -> {
                                        val order = ((cellY ?: 0) * 100) + (cellX ?: 0)
                                        val list = folderChildren.getOrPut(container) { mutableListOf() }
                                        if (list.none { it.second == matched.componentKey }) {
                                            list.add(order to matched.componentKey)
                                        }
                                    }
                                    else -> {
                                        rawEntries.add(
                                            RawLayoutEntry(
                                                isFolder = false,
                                                title = title.ifBlank { matched.label },
                                                page = screen.coerceAtLeast(0),
                                                cellX = cellX,
                                                cellY = cellY,
                                                cellIndex = null,
                                                componentKey = matched.componentKey
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                dockPairs.sortedBy { it.first }.forEach { (_, key) ->
                    if (key !in dockKeys) dockKeys.add(key)
                }

                foldersById.forEach { (folderId, folderEntry) ->
                    val childKeys = folderChildren[folderId]
                        .orEmpty()
                        .sortedBy { it.first }
                        .map { it.second }
                        .distinct()
                    if (childKeys.isNotEmpty()) {
                        rawEntries.add(folderEntry.copy(folderAppKeys = childKeys))
                    }
                }
            }
        }

        // 2. Fallback tables for Smart Launcher or custom launcher SQLite schemas
        if (rawEntries.isEmpty()) {
            for (tableName in listOf("home_items", "desktop", "home", "items", "shortcuts")) {
                if (tableName !in tables) continue
                val cols = readTableColumns(db, tableName)
                val appCol = pickColumn(cols, "intent", "component", "componentName", "package", "packageName", "uri", "data")
                val titleCol = pickColumn(cols, "title", "name", "label")
                val pageCol = pickColumn(cols, "screen", "page", "pageIndex", "screen_index")
                val xCol = pickColumn(cols, "cellX", "x", "col", "column")
                val yCol = pickColumn(cols, "cellY", "y", "row")
                if (appCol == null) continue

                val selectCols = listOfNotNull(appCol, titleCol, pageCol, xCol, yCol).distinct()
                runCatching {
                    db.rawQuery("SELECT ${selectCols.joinToString(", ")} FROM $tableName LIMIT 300", null).use { c ->
                        val iApp = c.getColumnIndex(appCol)
                        val iTitle = if (titleCol != null) c.getColumnIndex(titleCol) else -1
                        val iPage = if (pageCol != null) c.getColumnIndex(pageCol) else -1
                        val iX = if (xCol != null) c.getColumnIndex(xCol) else -1
                        val iY = if (yCol != null) c.getColumnIndex(yCol) else -1
                        while (c.moveToNext()) {
                            val token = if (iApp >= 0 && !c.isNull(iApp)) c.getString(iApp).orEmpty() else continue
                            val matched = matchApp(token, installedApps) ?: continue
                            val page = if (iPage >= 0 && !c.isNull(iPage)) c.getInt(iPage).coerceAtLeast(0) else 0
                            val cx = if (iX >= 0 && !c.isNull(iX)) c.getInt(iX) else null
                            val cy = if (iY >= 0 && !c.isNull(iY)) c.getInt(iY) else null
                            val title = if (iTitle >= 0 && !c.isNull(iTitle)) c.getString(iTitle).orEmpty() else matched.label
                            rawEntries.add(
                                RawLayoutEntry(
                                    isFolder = false,
                                    title = title.ifBlank { matched.label },
                                    page = page,
                                    cellX = cx,
                                    cellY = cy,
                                    cellIndex = null,
                                    componentKey = matched.componentKey
                                )
                            )
                        }
                    }
                }
                if (rawEntries.isNotEmpty()) break
            }
        }

        val normalized = normalizeAndPlaceItems(rawEntries, gridCols, gridRows)
        return SqliteLayoutExtract(dockKeys = dockKeys, homeItems = normalized)
    }

    fun extractFromJsonObjects(
        roots: List<JSONObject>,
        entries: Map<String, Any?>,
        installedApps: List<AppInfo>,
        gridCols: Int,
        gridRows: Int,
        matchApp: (String, List<AppInfo>) -> AppInfo?
    ): List<HomeItem> {
        if (installedApps.isEmpty()) return emptyList()
        val rawEntries = mutableListOf<RawLayoutEntry>()

        for (root in roots) {
            collectFromJsonObject(root, installedApps, matchApp, rawEntries)
        }

        // Also check stringified JSON arrays/objects that came from XML preferences or flattened maps
        for (key in listOf("homeItems", "folders", "pages", "homePages", "screens", "desktop_items", "sl_home_items", "favorites", "items")) {
            val raw = entries[key]?.toString()?.trim() ?: continue
            if (raw.startsWith("[")) {
                val arr = runCatching { JSONArray(raw) }.getOrNull() ?: continue
                when (key) {
                    "folders" -> collectFolderArray(arr, defaultPage = 0, installedApps, matchApp, rawEntries)
                    "pages", "homePages", "screens" -> collectPagesArray(arr, installedApps, matchApp, rawEntries)
                    else -> collectItemArray(arr, defaultPage = 0, installedApps, matchApp, rawEntries)
                }
            }
        }

        return normalizeAndPlaceItems(rawEntries, gridCols, gridRows)
    }

    data class XmlLayoutExtract(
        val dockKeys: List<String> = emptyList(),
        val homeItems: List<HomeItem> = emptyList()
    )

    fun extractFromXml(
        xml: String,
        installedApps: List<AppInfo>,
        gridCols: Int,
        gridRows: Int,
        matchApp: (String, List<AppInfo>) -> AppInfo?
    ): List<HomeItem> = extractXmlLayout(xml, installedApps, gridCols, gridRows, matchApp).homeItems

    fun extractXmlLayout(
        xml: String,
        installedApps: List<AppInfo>,
        gridCols: Int,
        gridRows: Int,
        matchApp: (String, List<AppInfo>) -> AppInfo?
    ): XmlLayoutExtract {
        if (installedApps.isEmpty()) return XmlLayoutExtract()
        val rawEntries = mutableListOf<RawLayoutEntry>()
        val dockPairs = mutableListOf<Pair<Int, String>>()
        runCatching {
            val parser = Xml.newPullParser()
            parser.setInput(StringReader(xml))
            var event = parser.eventType
            var activeFolderTitle: String? = null
            var activeFolderPage = 0
            var activeFolderX: Int? = null
            var activeFolderY: Int? = null
            val activeFolderApps = mutableListOf<String>()

            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.orEmpty().lowercase()
                        when (tag) {
                            "folder" -> {
                                activeFolderTitle = attr(parser, "title", "name", "label").ifBlank { "Folder" }
                                activeFolderPage = attrInt(parser, "screen", "page") ?: 0
                                activeFolderX = attrInt(parser, "cellX", "x", "col")
                                activeFolderY = attrInt(parser, "cellY", "y", "row")
                                activeFolderApps.clear()
                            }
                            "favorite", "app", "shortcut", "item" -> {
                                val container = attrInt(parser, "container")
                                val token = attr(parser, "component", "componentName", "intent", "uri", "packageName", "package", "pkg")
                                val matched = matchApp(token, installedApps)
                                if (matched != null) {
                                    if (activeFolderTitle != null) {
                                        if (matched.componentKey !in activeFolderApps) {
                                            activeFolderApps.add(matched.componentKey)
                                        }
                                    } else if (container == -101) {
                                        val screen = (attrInt(parser, "screen", "page") ?: 0).coerceAtLeast(0)
                                        val cellX = attrInt(parser, "cellX", "x", "col", "rank") ?: dockPairs.size
                                        val order = screen * 100 + cellX
                                        dockPairs.add(order to matched.componentKey)
                                    } else {
                                        rawEntries.add(
                                            RawLayoutEntry(
                                                isFolder = false,
                                                title = attr(parser, "title", "label").ifBlank { matched.label },
                                                page = (attrInt(parser, "screen", "page") ?: 0).coerceAtLeast(0),
                                                cellX = attrInt(parser, "cellX", "x", "col"),
                                                cellY = attrInt(parser, "cellY", "y", "row"),
                                                cellIndex = attrInt(parser, "cellIndex", "position", "index"),
                                                componentKey = matched.componentKey
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name.equals("folder", ignoreCase = true) && activeFolderTitle != null) {
                            if (activeFolderApps.isNotEmpty()) {
                                rawEntries.add(
                                    RawLayoutEntry(
                                        isFolder = true,
                                        title = activeFolderTitle,
                                        page = activeFolderPage.coerceAtLeast(0),
                                        cellX = activeFolderX,
                                        cellY = activeFolderY,
                                        cellIndex = null,
                                        folderAppKeys = activeFolderApps.toList()
                                    )
                                )
                            }
                            activeFolderTitle = null
                            activeFolderApps.clear()
                        }
                    }
                }
                event = parser.next()
            }
        }
        val dockKeys = dockPairs.sortedBy { it.first }.map { it.second }.distinct()
        return XmlLayoutExtract(
            dockKeys = dockKeys,
            homeItems = normalizeAndPlaceItems(rawEntries, gridCols, gridRows)
        )
    }

    private fun collectFromJsonObject(
        root: JSONObject,
        installedApps: List<AppInfo>,
        matchApp: (String, List<AppInfo>) -> AppInfo?,
        out: MutableList<RawLayoutEntry>
    ) {
        val searchRoots = buildList {
            add(root)
            root.optJSONObject("desktop")?.let { add(it) }
            root.optJSONObject("workspace")?.let { add(it) }
            root.optJSONObject("layout")?.let { add(it) }
            root.optJSONObject("home")?.let { add(it) }
            root.optJSONObject("homeScreen")?.let { add(it) }
            root.optJSONObject("preferences")?.let { add(it) }
        }

        for (obj in searchRoots) {
            obj.optJSONArray("homeItems")?.let {
                collectItemArray(it, defaultPage = 0, installedApps, matchApp, out)
            }
            obj.optJSONArray("folders")?.let {
                collectFolderArray(it, defaultPage = 0, installedApps, matchApp, out)
            }
            for (pageKey in listOf("pages", "homePages", "screens")) {
                obj.optJSONArray(pageKey)?.let {
                    collectPagesArray(it, installedApps, matchApp, out)
                }
            }
            for (itemKey in listOf("items", "elements", "icons", "shortcuts", "favorites")) {
                obj.optJSONArray(itemKey)?.let {
                    collectItemArray(it, defaultPage = 0, installedApps, matchApp, out)
                }
            }
        }
    }

    private fun collectPagesArray(
        pagesArr: JSONArray,
        installedApps: List<AppInfo>,
        matchApp: (String, List<AppInfo>) -> AppInfo?,
        out: MutableList<RawLayoutEntry>
    ) {
        for (i in 0 until pagesArr.length()) {
            val pageObj = pagesArr.optJSONObject(i)
            val pageArr = pagesArr.optJSONArray(i)
            when {
                pageObj != null -> {
                    val pageIdx = optIntAny(pageObj, "page", "screen", "index", "pageIndex") ?: i
                    pageObj.optJSONArray("folders")?.let {
                        collectFolderArray(it, defaultPage = pageIdx, installedApps, matchApp, out)
                    }
                    for (listKey in listOf("items", "elements", "icons", "shortcuts", "apps", "homeItems", "favorites")) {
                        pageObj.optJSONArray(listKey)?.let {
                            collectItemArray(it, defaultPage = pageIdx, installedApps, matchApp, out)
                        }
                    }
                }
                pageArr != null -> {
                    collectItemArray(pageArr, defaultPage = i, installedApps, matchApp, out)
                }
            }
        }
    }

    private fun collectFolderArray(
        arr: JSONArray,
        defaultPage: Int,
        installedApps: List<AppInfo>,
        matchApp: (String, List<AppInfo>) -> AppInfo?,
        out: MutableList<RawLayoutEntry>
    ) {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val title = optStringAny(obj, "title", "name", "label").ifBlank { "Folder" }
            val page = (optIntAny(obj, "page", "screen", "pageIndex") ?: defaultPage).coerceAtLeast(0)
            val cellX = optIntAny(obj, "cellX", "x", "col", "column")
            val cellY = optIntAny(obj, "cellY", "y", "row")
            val cellIndex = optIntAny(obj, "cellIndex", "position", "index")
            val apps = extractFolderChildKeys(obj, installedApps, matchApp)
            if (apps.isNotEmpty()) {
                out.add(
                    RawLayoutEntry(
                        isFolder = true,
                        title = title,
                        page = page,
                        cellX = cellX,
                        cellY = cellY,
                        cellIndex = cellIndex,
                        folderAppKeys = apps
                    )
                )
            }
        }
    }

    private fun collectItemArray(
        arr: JSONArray,
        defaultPage: Int,
        installedApps: List<AppInfo>,
        matchApp: (String, List<AppInfo>) -> AppInfo?,
        out: MutableList<RawLayoutEntry>
    ) {
        val pendingFoldersById = LinkedHashMap<String, RawLayoutEntry>()
        val pendingChildrenByParent = LinkedHashMap<String, MutableList<String>>()

        for (i in 0 until arr.length()) {
            val itemObj = arr.optJSONObject(i)
            if (itemObj == null) {
                // Plain string item inside a page array
                val token = arr.optString(i, "")
                val matched = matchApp(token, installedApps) ?: continue
                out.add(
                    RawLayoutEntry(
                        isFolder = false,
                        title = matched.label,
                        page = defaultPage.coerceAtLeast(0),
                        cellX = null,
                        cellY = null,
                        cellIndex = null,
                        componentKey = matched.componentKey
                    )
                )
                continue
            }

            val container = optIntAny(itemObj, "container")
            if (container == -101) continue // Dock/hotseat item handled separately

            val typeRaw = optStringAny(itemObj, "type", "itemType", "kind").lowercase()
            val nestedApps = extractFolderChildKeys(itemObj, installedApps, matchApp)
            val isFolder = typeRaw == "folder" ||
                typeRaw == "2" ||
                typeRaw == "category" ||
                nestedApps.isNotEmpty()
            val isWidget = typeRaw.contains("widget") || typeRaw == "4" || typeRaw == "5"
            if (isWidget) continue

            val page = (optIntAny(itemObj, "page", "screen", "pageIndex") ?: defaultPage).coerceAtLeast(0)
            val cellX = optIntAny(itemObj, "cellX", "x", "col", "column")
            val cellY = optIntAny(itemObj, "cellY", "y", "row")
            val cellIndex = optIntAny(itemObj, "cellIndex", "position", "index")

            if (isFolder) {
                val title = optStringAny(itemObj, "title", "name", "label").ifBlank { "Folder" }
                val folderId = optStringAny(itemObj, "id", "_id", "folderId")
                val entry = RawLayoutEntry(
                    isFolder = true,
                    title = title,
                    page = page,
                    cellX = cellX,
                    cellY = cellY,
                    cellIndex = cellIndex,
                    folderAppKeys = nestedApps
                )
                if (folderId.isNotBlank() && nestedApps.isEmpty()) {
                    pendingFoldersById[folderId] = entry
                } else if (nestedApps.isNotEmpty()) {
                    out.add(entry)
                }
            } else {
                val token = optStringAny(
                    itemObj,
                    "componentKey", "component", "componentName", "intent", "uri", "packageName", "package", "pkg", "app"
                )
                val matched = matchApp(token, installedApps) ?: continue
                val parentId = optStringAny(itemObj, "folderId", "parentId")
                    .ifBlank { if (container != null && container > 0) container.toString() else "" }
                if (parentId.isNotBlank()) {
                    val list = pendingChildrenByParent.getOrPut(parentId) { mutableListOf() }
                    if (matched.componentKey !in list) list.add(matched.componentKey)
                } else {
                    out.add(
                        RawLayoutEntry(
                            isFolder = false,
                            title = optStringAny(itemObj, "title", "label", "name").ifBlank { matched.label },
                            page = page,
                            cellX = cellX,
                            cellY = cellY,
                            cellIndex = cellIndex,
                            componentKey = matched.componentKey
                        )
                    )
                }
            }
        }

        pendingFoldersById.forEach { (id, entry) ->
            val children = pendingChildrenByParent[id].orEmpty().distinct()
            if (children.isNotEmpty()) {
                out.add(entry.copy(folderAppKeys = children))
            }
        }
    }

    private fun extractFolderChildKeys(
        folderObj: JSONObject,
        installedApps: List<AppInfo>,
        matchApp: (String, List<AppInfo>) -> AppInfo?
    ): List<String> {
        val result = mutableListOf<String>()
        for (key in listOf("appComponentKeys", "apps", "items", "children", "shortcuts", "packages", "content")) {
            val arr = folderObj.optJSONArray(key) ?: continue
            for (i in 0 until arr.length()) {
                val childObj = arr.optJSONObject(i)
                val token = if (childObj != null) {
                    optStringAny(
                        childObj,
                        "componentKey", "component", "componentName", "intent", "uri", "packageName", "package", "pkg", "app"
                    )
                } else {
                    arr.optString(i, "")
                }
                matchApp(token, installedApps)?.let { app ->
                    if (app.componentKey !in result) result.add(app.componentKey)
                }
            }
            if (result.isNotEmpty()) break
        }
        return result
    }

    private fun normalizeAndPlaceItems(
        rawEntries: List<RawLayoutEntry>,
        gridCols: Int,
        gridRows: Int
    ): List<HomeItem> {
        if (rawEntries.isEmpty()) return emptyList()
        val cols = gridCols.coerceIn(3, 7)
        val rows = gridRows.coerceIn(3, 8)
        val pageCapacity = cols * rows
        val minPage = rawEntries.minOf { it.page.coerceAtLeast(0) }

        val occupied = mutableSetOf<Pair<Int, Int>>()
        val seenFolderSignatures = mutableSetOf<String>()
        val seenTopLevelApps = mutableSetOf<String>()
        val result = mutableListOf<HomeItem>()
        var folderCounter = 0
        var appCounter = 0

        for (entry in rawEntries) {
            val basePage = (entry.page.coerceAtLeast(0) - minPage).coerceIn(0, 15)
            val preferredCell = when {
                entry.cellIndex != null && entry.cellIndex >= 0 -> entry.cellIndex.coerceIn(0, pageCapacity - 1)
                entry.cellX != null || entry.cellY != null -> {
                    val cx = (entry.cellX ?: 0).coerceIn(0, cols - 1)
                    val cy = (entry.cellY ?: 0).coerceIn(0, rows - 1)
                    (cy * cols + cx).coerceIn(0, pageCapacity - 1)
                }
                else -> -1
            }

            if (entry.isFolder) {
                val distinctApps = entry.folderAppKeys.distinct()
                if (distinctApps.isEmpty()) continue
                val sig = "${entry.title.lowercase()}|$basePage|${distinctApps.sorted().joinToString(",")}"
                if (!seenFolderSignatures.add(sig)) continue

                val (page, cell) = findFreeCell(basePage, preferredCell, pageCapacity, occupied)
                occupied.add(page to cell)
                result.add(
                    HomeFolderItem(
                        id = "restored_folder_${folderCounter++}",
                        title = entry.title.ifBlank { "Folder" },
                        appComponentKeys = distinctApps,
                        page = page,
                        cellIndex = cell
                    )
                )
            } else {
                val key = entry.componentKey ?: continue
                if (!seenTopLevelApps.add("$basePage|$key")) continue

                val (page, cell) = findFreeCell(basePage, preferredCell, pageCapacity, occupied)
                occupied.add(page to cell)
                result.add(
                    HomeAppItem(
                        id = "restored_app_${appCounter++}",
                        componentKey = key,
                        page = page,
                        cellIndex = cell
                    )
                )
            }
        }
        return result
    }

    private fun findFreeCell(
        startPage: Int,
        preferredCell: Int,
        pageCapacity: Int,
        occupied: Set<Pair<Int, Int>>
    ): Pair<Int, Int> {
        if (preferredCell in 0 until pageCapacity && (startPage to preferredCell) !in occupied) {
            return startPage to preferredCell
        }
        for (p in startPage..15) {
            for (c in 0 until pageCapacity) {
                if ((p to c) !in occupied) return p to c
            }
        }
        return startPage to 0
    }

    private fun readTableColumns(db: SQLiteDatabase, table: String): Set<String> {
        val cols = mutableSetOf<String>()
        runCatching {
            db.rawQuery("PRAGMA table_info($table)", null).use { c ->
                val nameIdx = c.getColumnIndex("name")
                if (nameIdx >= 0) {
                    while (c.moveToNext()) {
                        c.getString(nameIdx)?.trim()?.takeIf { it.isNotEmpty() }?.let { cols.add(it) }
                    }
                }
            }
        }
        return cols
    }

    private fun pickColumn(available: Set<String>, vararg candidates: String): String? {
        for (cand in candidates) {
            available.firstOrNull { it.equals(cand, ignoreCase = true) }?.let { return it }
        }
        return null
    }

    private fun optStringAny(obj: JSONObject, vararg keys: String): String {
        for (k in keys) {
            val v = obj.optString(k, "").trim()
            if (v.isNotEmpty() && v != "null") return v
        }
        return ""
    }

    private fun optIntAny(obj: JSONObject, vararg keys: String): Int? {
        for (k in keys) {
            if (!obj.has(k) || obj.isNull(k)) continue
            val raw = obj.opt(k)
            when (raw) {
                is Number -> return raw.toInt()
                is String -> raw.trim().toIntOrNull()?.let { return it }
            }
        }
        return null
    }

    private fun attr(parser: XmlPullParser, vararg names: String): String {
        for (n in names) {
            val v = parser.getAttributeValue(null, n)?.trim()
            if (!v.isNullOrBlank()) return v
        }
        return ""
    }

    private fun attrInt(parser: XmlPullParser, vararg names: String): Int? {
        for (n in names) {
            parser.getAttributeValue(null, n)?.trim()?.toIntOrNull()?.let { return it }
        }
        return null
    }
}
