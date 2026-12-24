package com.example.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Xml
import com.example.model.AppInfo
import com.example.model.FixelSettingsState
import com.example.model.FolderBackgroundMode
import com.example.model.FolderShape
import com.example.model.HomeAppItem
import com.example.model.HomeFolderItem
import com.example.model.HomeItem
import com.example.model.IconPackInfo
import com.example.model.IconShape
import com.example.model.SearchBarPosition
import com.example.model.ThemeMode
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.File
import java.io.StringReader
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream
import kotlin.math.roundToInt

enum class BackupSourceLauncher(val displayName: String) {
    FIXEL("Fixel Launcher"),
    LAWNCHAIR("Lawnchair"),
    SMART_LAUNCHER("Smart Launcher"),
    NOVA_LAUNCHER("Nova Launcher")
}

data class ExternalLauncherRestoreResult(
    val sourceLauncher: BackupSourceLauncher,
    val restoredSettings: FixelSettingsState,
    val restoredDockKeys: List<String>? = null,
    val restoredHomeItems: List<HomeItem>? = null,
    val appliedSettingCount: Int,
    val summary: String
)

/**
 * Parses and restores home screen, dock, icon, folder, and gesture settings from:
 * - Fixel Launcher backups (.json)
 * - Lawnchair backups (.lawnchairbackup, .bk, .zip, .json, .xml, launcher.db)
 * - Smart Launcher backups (.slbk, .zip, .json, .xml, .db)
 * - Nova Launcher backups (.novabackup, .zip, shared_prefs .xml, nova.db, .json)
 */
object ExternalLauncherBackupImporter {

    fun importFromBytes(
        bytes: ByteArray,
        fileName: String? = null,
        currentSettings: FixelSettingsState,
        installedApps: List<AppInfo> = emptyList(),
        availableIconPacks: List<IconPackInfo> = emptyList(),
        context: Context? = null
    ): Result<ExternalLauncherRestoreResult> {
        if (bytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("Backup file is empty"))
        }

        val lowerName = fileName.orEmpty().lowercase()
        // Detect ZIP archive header (PK\x03\x04)
        if (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
            return importFromZipArchive(
                bytes = bytes,
                fileName = lowerName,
                currentSettings = currentSettings,
                installedApps = installedApps,
                availableIconPacks = availableIconPacks,
                context = context
            )
        }

        val text = runCatching {
            String(bytes, StandardCharsets.UTF_8).trim().removePrefix("\uFEFF")
        }.getOrElse {
            return Result.failure(IllegalArgumentException("Unsupported binary backup format"))
        }

        return importFromText(
            rawText = text,
            fileNameHint = lowerName,
            currentSettings = currentSettings,
            installedApps = installedApps,
            availableIconPacks = availableIconPacks
        )
    }

    fun importFromText(
        rawText: String,
        fileNameHint: String? = null,
        currentSettings: FixelSettingsState,
        installedApps: List<AppInfo> = emptyList(),
        availableIconPacks: List<IconPackInfo> = emptyList()
    ): Result<ExternalLauncherRestoreResult> {
        val trimmed = rawText.trim().removePrefix("\uFEFF")
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Backup content is empty"))
        }

        // Fast-path native Fixel Launcher JSON
        if (trimmed.startsWith("{")) {
            val rootObj = runCatching { JSONObject(trimmed) }.getOrNull()
                ?: return Result.failure(IllegalArgumentException("Invalid JSON backup"))
            val launcherTag = rootObj.optString("launcher", "").lowercase()
            if (rootObj.has("fixelSettings") || launcherTag.contains("fixel")) {
                val decoded = FixelSettingsPrefsCodec.decodeFixelBackupJson(trimmed, currentSettings)
                    .getOrElse { return Result.failure(it) }
                val dockKeys = extractMatchedAppKeys(
                    arr = rootObj.optJSONArray("dockApps"),
                    installedApps = installedApps
                )
                val homeItems = ExternalBackupLayoutExtractor.extractFromJsonObjects(
                    roots = listOf(rootObj),
                    entries = emptyMap(),
                    installedApps = installedApps,
                    gridCols = decoded.gridColumns,
                    gridRows = decoded.gridRows,
                    matchApp = ::matchAppFromIntentOrPackage
                ).takeIf { it.isNotEmpty() }
                return Result.success(
                    ExternalLauncherRestoreResult(
                        sourceLauncher = BackupSourceLauncher.FIXEL,
                        restoredSettings = decoded,
                        restoredDockKeys = dockKeys,
                        restoredHomeItems = homeItems,
                        appliedSettingCount = 12,
                        summary = buildRestoreSummary(
                            source = BackupSourceLauncher.FIXEL,
                            settings = decoded,
                            dockKeys = dockKeys,
                            homeItems = homeItems
                        )
                    )
                )
            }

            val flatMap = mutableMapOf<String, Any?>()
            flattenJsonObject(rootObj, flatMap)
            val source = detectSourceFromMapAndText(flatMap, trimmed, fileNameHint)
            return mapKeyValuesToRestoreResult(
                source = source,
                entries = flatMap,
                rawJsonRoots = listOf(rootObj),
                currentSettings = currentSettings,
                installedApps = installedApps,
                availableIconPacks = availableIconPacks
            )
        }

        if (trimmed.startsWith("<")) {
            val xmlMap = parseSharedPrefsXml(trimmed)
                ?: return Result.failure(IllegalArgumentException("Could not parse XML preferences backup"))
            val source = detectSourceFromMapAndText(xmlMap, trimmed, fileNameHint)
            val xmlExtract = ExternalBackupLayoutExtractor.extractXmlLayout(
                xml = trimmed,
                installedApps = installedApps,
                gridCols = currentSettings.gridColumns,
                gridRows = currentSettings.gridRows,
                matchApp = ::matchAppFromIntentOrPackage
            )
            return mapKeyValuesToRestoreResult(
                source = source,
                entries = xmlMap,
                rawJsonRoots = emptyList(),
                currentSettings = currentSettings,
                installedApps = installedApps,
                availableIconPacks = availableIconPacks,
                extraDockKeys = xmlExtract.dockKeys.takeIf { it.isNotEmpty() },
                extraHomeItems = xmlExtract.homeItems.takeIf { it.isNotEmpty() }
            )
        }

        // Key=Value plain text backup fallback (used by some launcher text exports)
        val kvMap = parseKeyValueLines(trimmed)
        if (kvMap.isNotEmpty()) {
            val source = detectSourceFromMapAndText(kvMap, trimmed, fileNameHint)
            return mapKeyValuesToRestoreResult(
                source = source,
                entries = kvMap,
                rawJsonRoots = emptyList(),
                currentSettings = currentSettings,
                installedApps = installedApps,
                availableIconPacks = availableIconPacks
            )
        }

        return Result.failure(IllegalArgumentException("Unrecognized backup format. Supported: Fixel, Lawnchair, Smart Launcher, Nova Launcher."))
    }

    private fun isSqliteHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 16) return false
        val header = "SQLite format 3\u0000"
        for (i in header.indices) {
            if (bytes[i] != header[i].code.toByte()) return false
        }
        return true
    }

    private fun importFromZipArchive(
        bytes: ByteArray,
        fileName: String,
        currentSettings: FixelSettingsState,
        installedApps: List<AppInfo>,
        availableIconPacks: List<IconPackInfo>,
        context: Context?
    ): Result<ExternalLauncherRestoreResult> {
        val combinedEntries = mutableMapOf<String, Any?>()
        val jsonCandidates = mutableListOf<JSONObject>()
        val xmlRawCandidates = mutableListOf<String>()
        var detectedXmlSource: BackupSourceLauncher? = null
        val sqliteDbBlobs = mutableListOf<Pair<String, ByteArray>>()

        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val entryName = entry.name.lowercase()
                    val entryBytes = zis.readBytes()
                    if (entryBytes.isNotEmpty()) {
                        val isSqlite = entryName.endsWith(".db") ||
                            entryName.endsWith(".sqlite") ||
                            entryName.endsWith(".sqlite3") ||
                            isSqliteHeader(entryBytes)

                        if (isSqlite) {
                            sqliteDbBlobs.add(entryName to entryBytes)
                            when {
                                entryName.contains("nova") || entryName.contains("teslacoilsw") ->
                                    detectedXmlSource = BackupSourceLauncher.NOVA_LAUNCHER
                                entryName.contains("lawnchair") || entryName.contains("launcher.db") ->
                                    if (detectedXmlSource == null) detectedXmlSource = BackupSourceLauncher.LAWNCHAIR
                                entryName.contains("smart") || entryName.contains("ginlemon") || entryName.contains("flower") ->
                                    if (detectedXmlSource == null) detectedXmlSource = BackupSourceLauncher.SMART_LAUNCHER
                            }
                        } else {
                            val textCandidate = runCatching {
                                String(entryBytes, StandardCharsets.UTF_8).trim().removePrefix("\uFEFF")
                            }.getOrNull()
                            when {
                                !textCandidate.isNullOrBlank() && textCandidate.startsWith("{") -> {
                                    val obj = runCatching { JSONObject(textCandidate) }.getOrNull()
                                    if (obj != null) {
                                        if (obj.has("fixelSettings")) {
                                            return importFromText(textCandidate, entryName, currentSettings, installedApps, availableIconPacks)
                                        }
                                        jsonCandidates.add(obj)
                                        flattenJsonObject(obj, combinedEntries)
                                        when {
                                            entryName.contains("ginlemon") || entryName.contains("smart") || entryName.contains("slbk") ->
                                                detectedXmlSource = BackupSourceLauncher.SMART_LAUNCHER
                                            entryName.contains("lawnchair") ->
                                                if (detectedXmlSource == null) detectedXmlSource = BackupSourceLauncher.LAWNCHAIR
                                            entryName.contains("nova") || entryName.contains("teslacoilsw") ->
                                                detectedXmlSource = BackupSourceLauncher.NOVA_LAUNCHER
                                        }
                                    }
                                }
                                !textCandidate.isNullOrBlank() && textCandidate.startsWith("<") -> {
                                    xmlRawCandidates.add(textCandidate)
                                    parseSharedPrefsXml(textCandidate)?.let { parsed ->
                                        parsed.forEach { (k, v) ->
                                            if (v != null && (!combinedEntries.containsKey(k) || v.toString().isNotBlank())) {
                                                combinedEntries[k] = v
                                            }
                                        }
                                        when {
                                            entryName.contains("teslacoilsw") || entryName.contains("nova") ->
                                                detectedXmlSource = BackupSourceLauncher.NOVA_LAUNCHER
                                            entryName.contains("lawnchair") || entryName.contains("launcher3") ->
                                                detectedXmlSource = BackupSourceLauncher.LAWNCHAIR
                                            entryName.contains("ginlemon") || entryName.contains("smart") ->
                                                detectedXmlSource = BackupSourceLauncher.SMART_LAUNCHER
                                        }
                                    }
                                }
                                !textCandidate.isNullOrBlank() && (
                                    entryName.endsWith(".properties") ||
                                        entryName.endsWith(".cfg") ||
                                        entryName.endsWith(".conf") ||
                                        entryName.endsWith(".txt")
                                    ) -> {
                                    parseKeyValueLines(textCandidate).forEach { (k, v) ->
                                        if (!combinedEntries.containsKey(k)) combinedEntries[k] = v
                                    }
                                }
                            }
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val dockKeysFromDb = mutableListOf<String>()
        val homeItemsFromDb = mutableListOf<HomeItem>()
        if (context != null && sqliteDbBlobs.isNotEmpty()) {
            sqliteDbBlobs.forEach { (_, dbBytes) ->
                val extracted = extractSqliteDockAndPrefs(
                    context = context,
                    dbBytes = dbBytes,
                    installedApps = installedApps,
                    gridCols = currentSettings.gridColumns,
                    gridRows = currentSettings.gridRows
                )
                extracted.settingsEntries.forEach { (k, v) ->
                    if (!combinedEntries.containsKey(k)) combinedEntries[k] = v
                }
                extracted.dockKeys.forEach { key ->
                    if (key !in dockKeysFromDb) dockKeysFromDb.add(key)
                }
                if (homeItemsFromDb.isEmpty() && extracted.homeItems.isNotEmpty()) {
                    homeItemsFromDb.addAll(extracted.homeItems)
                }
            }
        }

        val xmlExtracts = if (xmlRawCandidates.isNotEmpty()) {
            xmlRawCandidates.map { xml ->
                ExternalBackupLayoutExtractor.extractXmlLayout(
                    xml = xml,
                    installedApps = installedApps,
                    gridCols = currentSettings.gridColumns,
                    gridRows = currentSettings.gridRows,
                    matchApp = ::matchAppFromIntentOrPackage
                )
            }
        } else {
            emptyList()
        }
        if (dockKeysFromDb.isEmpty()) {
            xmlExtracts.flatMap { it.dockKeys }.forEach { key ->
                if (key !in dockKeysFromDb) dockKeysFromDb.add(key)
            }
        }
        val xmlHomeItems = if (homeItemsFromDb.isEmpty()) {
            xmlExtracts.flatMap { it.homeItems }.takeIf { it.isNotEmpty() }
        } else {
            null
        }
        val extraHomeItems = homeItemsFromDb.takeIf { it.isNotEmpty() } ?: xmlHomeItems

        if (combinedEntries.isEmpty() && dockKeysFromDb.isEmpty() && extraHomeItems.isNullOrEmpty()) {
            return Result.failure(
                IllegalArgumentException("No readable launcher settings found inside backup archive")
            )
        }

        val source = detectedXmlSource
            ?: when {
                fileName.endsWith(".novabackup") || fileName.contains("nova") -> BackupSourceLauncher.NOVA_LAUNCHER
                fileName.endsWith(".slbk") || fileName.contains("smart") -> BackupSourceLauncher.SMART_LAUNCHER
                fileName.endsWith(".lawnchairbackup") || fileName.contains("lawnchair") || fileName.endsWith(".bk") -> BackupSourceLauncher.LAWNCHAIR
                else -> detectSourceFromMapAndText(combinedEntries, combinedEntries.keys.joinToString(" "), fileName)
            }

        return mapKeyValuesToRestoreResult(
            source = source,
            entries = combinedEntries,
            rawJsonRoots = jsonCandidates,
            currentSettings = currentSettings,
            installedApps = installedApps,
            availableIconPacks = availableIconPacks,
            extraDockKeys = dockKeysFromDb.takeIf { it.isNotEmpty() },
            extraHomeItems = extraHomeItems
        )
    }

    private data class SqliteExtractResult(
        val dockKeys: List<String> = emptyList(),
        val homeItems: List<HomeItem> = emptyList(),
        val settingsEntries: Map<String, Any?> = emptyMap()
    )

    private fun extractSqliteDockAndPrefs(
        context: Context,
        dbBytes: ByteArray,
        installedApps: List<AppInfo>,
        gridCols: Int,
        gridRows: Int
    ): SqliteExtractResult = runCatching {
        val tempFile = File.createTempFile("launcher_import_", ".db", context.cacheDir)
        var dockKeys = emptyList<String>()
        var homeItems = emptyList<HomeItem>()
        val settingsMap = mutableMapOf<String, Any?>()
        try {
            tempFile.writeBytes(dbBytes)
            SQLiteDatabase.openDatabase(tempFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                val tables = mutableSetOf<String>()
                runCatching {
                    db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { tc ->
                        while (tc.moveToNext()) {
                            tc.getString(0)?.lowercase()?.let { tables.add(it) }
                        }
                    }
                }

                // 1. Extract desktop icons, folders, and dock apps
                val layout = ExternalBackupLayoutExtractor.extractFromSqliteDatabase(
                    db = db,
                    tables = tables,
                    installedApps = installedApps,
                    gridCols = gridCols,
                    gridRows = gridRows,
                    matchApp = ::matchAppFromIntentOrPackage
                )
                dockKeys = layout.dockKeys
                homeItems = layout.homeItems

                // 2. Smart Launcher / custom key-value preference tables
                for (prefTable in listOf("preferences", "settings", "prefs", "shared_prefs", "config")) {
                    if (prefTable in tables) {
                        runCatching {
                            db.rawQuery("SELECT * FROM $prefTable LIMIT 300", null).use { c ->
                                if (c.columnCount >= 2) {
                                    while (c.moveToNext()) {
                                        val k = c.getString(0)?.trim()
                                        val v = c.getString(1)?.trim()
                                        if (!k.isNullOrBlank() && !v.isNullOrBlank()) {
                                            settingsMap[k] = v
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } finally {
            tempFile.delete()
        }
        SqliteExtractResult(dockKeys = dockKeys, homeItems = homeItems, settingsEntries = settingsMap)
    }.getOrDefault(SqliteExtractResult())

    private fun detectSourceFromMapAndText(
        entries: Map<String, Any?>,
        rawText: String,
        fileNameHint: String?
    ): BackupSourceLauncher {
        val hint = fileNameHint.orEmpty().lowercase()
        val launcherVal = entries["launcher"]?.toString().orEmpty().lowercase()
        val keysJoined = entries.keys.joinToString(" ").lowercase()
        val textLower = rawText.lowercase()

        return when {
            launcherVal.contains("nova") || hint.contains("nova") || hint.endsWith(".novabackup") ||
                keysJoined.contains("desktop_grid_") || keysJoined.contains("dock_icons_per_page") ||
                textLower.contains("com.teslacoilsw.launcher") -> BackupSourceLauncher.NOVA_LAUNCHER

            launcherVal.contains("smart") || hint.contains("smart") || hint.endsWith(".slbk") ||
                keysJoined.contains("sl_") || keysJoined.contains("flower_") ||
                keysJoined.contains("smart_launcher") || keysJoined.contains("ambient_theme") ||
                keysJoined.contains("home_grid_col") || textLower.contains("ginlemon") ||
                textLower.contains("com.smartlauncher") -> BackupSourceLauncher.SMART_LAUNCHER

            launcherVal.contains("lawnchair") || hint.contains("lawnchair") ||
                hint.endsWith(".lawnchairbackup") || hint.endsWith(".bk") ||
                keysJoined.contains("pref_workspace_") || keysJoined.contains("pref_dock_") ||
                keysJoined.contains("pref_allappscolumns") || keysJoined.contains("hotseat") ||
                keysJoined.contains("lawnicons") || textLower.contains("app.lawnchair") ||
                textLower.contains("ch.deletescape.lawnchair") -> BackupSourceLauncher.LAWNCHAIR

            else -> BackupSourceLauncher.FIXEL
        }
    }

    private fun mapKeyValuesToRestoreResult(
        source: BackupSourceLauncher,
        entries: Map<String, Any?>,
        rawJsonRoots: List<JSONObject>,
        currentSettings: FixelSettingsState,
        installedApps: List<AppInfo>,
        availableIconPacks: List<IconPackInfo>,
        extraDockKeys: List<String>? = null,
        extraHomeItems: List<HomeItem>? = null
    ): Result<ExternalLauncherRestoreResult> {
        var appliedCount = 0
        var updated = currentSettings

        fun intVal(vararg keys: String): Int? {
            for (k in keys) {
                val v = findEntryCaseInsensitive(entries, k) ?: continue
                when (v) {
                    is Number -> return v.toInt()
                    is String -> v.trim().toIntOrNull()?.let { return it }
                        ?: v.trim().toFloatOrNull()?.let { return it.roundToInt() }
                }
            }
            return null
        }

        fun floatVal(vararg keys: String): Float? {
            for (k in keys) {
                val v = findEntryCaseInsensitive(entries, k) ?: continue
                when (v) {
                    is Number -> return v.toFloat()
                    is String -> v.trim().toFloatOrNull()?.let { return it }
                }
            }
            return null
        }

        fun boolVal(vararg keys: String): Boolean? {
            for (k in keys) {
                val v = findEntryCaseInsensitive(entries, k) ?: continue
                when (v) {
                    is Boolean -> return v
                    is Number -> return v.toInt() != 0
                    is String -> when (v.trim().lowercase()) {
                        "true", "1", "yes", "on", "enabled" -> return true
                        "false", "0", "no", "off", "disabled" -> return false
                    }
                }
            }
            return null
        }

        fun strVal(vararg keys: String): String? {
            for (k in keys) {
                val v = findEntryCaseInsensitive(entries, k)?.toString()?.trim()
                if (!v.isNullOrBlank()) return v
            }
            return null
        }

        // 1. Desktop grid columns & rows
        intVal(
            "gridColumns", "pref_workspace_columns", "pref_workspace_cols", "workspace_columns",
            "desktop_grid_columns", "desktop_grid_cols", "desktop_columns", "home_grid_columns",
            "home_grid_col", "home_columns", "grid_columns", "gridCols", "columns", "numColumns"
        )?.let { cols ->
            updated = updated.copy(gridColumns = cols.coerceIn(3, 6))
            appliedCount++
        }
        intVal(
            "gridRows", "pref_workspace_rows", "workspace_rows", "desktop_grid_rows",
            "desktop_rows", "home_grid_rows", "home_grid_row", "home_rows", "grid_rows",
            "gridRows", "rows", "numRows"
        )?.let { rows ->
            updated = updated.copy(gridRows = rows.coerceIn(3, 7))
            appliedCount++
        }

        // 2. Home icon size (supports dp, scale factor, or Nova percentage e.g. 110%)
        floatVal(
            "homeIconSizeDp", "desktop_icon_size", "pref_icon_size_scale", "pref_iconSizeFactor",
            "iconSizeFactor", "icon_size_scale", "icon_size", "iconSize", "icon_scale",
            "home_icon_size", "sl_icon_size"
        )?.let { rawSize ->
            updated = updated.copy(homeIconSizeDp = normalizeIconSizeDp(rawSize))
            appliedCount++
        }

        // 3. Home labels
        boolVal(
            "showHomeLabels", "pref_show_desktop_labels", "pref_showIconLabels", "showDesktopLabels",
            "desktop_show_labels", "desktop_labels", "show_labels", "home_labels", "show_home_labels"
        )?.let { show ->
            updated = updated.copy(showHomeLabels = show)
            appliedCount++
        }
        boolVal("hide_labels", "hide_icon_labels", "hide_home_labels", "desktop_hide_labels", "pref_hideLabels", "hide_app_labels")?.let { hide ->
            updated = updated.copy(showHomeLabels = !hide)
            appliedCount++
        }

        // 4. Home margins & infinite scroll & lock
        floatVal("horizontalPaddingDp", "desktop_width_padding", "desktop_margin_horizontal")?.let { pad ->
            updated = updated.copy(horizontalPaddingDp = normalizePaddingDp(pad, 4f..36f))
            appliedCount++
        }
        floatVal("verticalPaddingDp", "desktop_height_padding", "desktop_margin_vertical")?.let { pad ->
            updated = updated.copy(verticalPaddingDp = normalizePaddingDp(pad, 4f..32f))
            appliedCount++
        }
        boolVal("infiniteScrolling", "desktop_infinite_scroll", "scroll_infinite", "pref_infinite_scroll")?.let { inf ->
            updated = updated.copy(infiniteScrolling = inf)
            appliedCount++
        }
        boolVal("lockHomeScreen", "pref_lock_desktop", "lock_desktop", "desktop_lock", "lock_home")?.let { lock ->
            updated = updated.copy(lockHomeScreen = lock)
            appliedCount++
        }

        // 5. Dock settings (enabled, count, size, labels, padding)
        boolVal("dockEnabled", "pref_dock_enabled", "dock_enabled", "dock_enable", "show_dock", "sl_dock_enabled")?.let { en ->
            updated = updated.copy(dockEnabled = en)
            appliedCount++
        }
        intVal(
            "dockIconCount", "pref_dock_columns", "pref_dock_cols", "pref_hotseat_cols", "dockColumns",
            "hotseatColumns", "dock_icons_per_page", "dock_icons", "dock_count", "dock_num_icons", "sl_dock_count"
        )?.let { count ->
            updated = updated.copy(dockIconCount = count.coerceIn(3, 6))
            appliedCount++
        }
        floatVal("dockIconSizeDp", "dock_icon_size", "hotseatIconSizeFactor", "pref_dock_icon_size", "sl_dock_icon_size")?.let { dSize ->
            updated = updated.copy(dockIconSizeDp = normalizeIconSizeDp(dSize))
            appliedCount++
        }
        boolVal("showDockLabels", "dock_show_labels", "dock_labels", "show_dock_labels")?.let { dLabels ->
            updated = updated.copy(showDockLabels = dLabels)
            appliedCount++
        }
        boolVal("dock_hide_labels")?.let { hide ->
            updated = updated.copy(showDockLabels = !hide)
            appliedCount++
        }
        floatVal("dockHorizontalPaddingDp", "dock_width_padding", "dock_padding_horizontal")?.let { pad ->
            updated = updated.copy(dockHorizontalPaddingDp = normalizePaddingDp(pad, 0f..36f))
            appliedCount++
        }
        floatVal("dockVerticalPaddingDp", "dock_height_padding", "dock_padding_vertical")?.let { pad ->
            updated = updated.copy(dockVerticalPaddingDp = normalizePaddingDp(pad, 0f..24f))
            appliedCount++
        }

        // 6. Drawer settings
        intVal(
            "drawerColumns", "pref_drawer_columns", "pref_drawer_cols", "pref_allAppsColumns",
            "drawer_grid_columns", "drawer_grid_cols", "drawer_columns", "drawer_cols", "category_columns"
        )?.let { dc ->
            updated = updated.copy(drawerColumns = dc.coerceIn(3, 7))
            appliedCount++
        }
        intVal("drawerRows", "drawer_grid_rows", "drawer_rows")?.let { dr ->
            updated = updated.copy(drawerRows = dr.coerceIn(4, 9))
            appliedCount++
        }
        boolVal("showDrawerLabels", "pref_show_drawer_labels", "showDrawerLabels", "drawer_show_labels", "drawer_labels")?.let { dl ->
            updated = updated.copy(showDrawerLabels = dl)
            appliedCount++
        }
        boolVal("hide_drawer_labels", "drawer_hide_labels")?.let { hide ->
            updated = updated.copy(showDrawerLabels = !hide)
            appliedCount++
        }
        boolVal("appSuggestionsEnabled", "pref_drawer_suggestions", "drawer_suggestions")?.let { sugg ->
            updated = updated.copy(appSuggestionsEnabled = sugg)
            appliedCount++
        }
        boolVal("drawerCategoriesEnabled", "category_bar", "sl_categories")?.let { cat ->
            updated = updated.copy(drawerCategoriesEnabled = cat)
            appliedCount++
        }

        // 7. Icon pack, shape & adaptive wallpaper tinting
        strVal(
            "activeIconPackId", "pref_icon_pack_id", "pref_iconPackPackage", "iconPackPackage",
            "icon_theme", "theme_icon_pack", "theme_pack", "icon_pack", "icon_pack_pkg", "sl_icon_pack", "nova_icon_pack"
        )?.let { rawPack ->
            updated = updated.copy(activeIconPackId = resolvePackIdFromExternal(rawPack, availableIconPacks))
            appliedCount++
        }
        strVal(
            "iconShape", "pref_icon_shape", "pref_iconShape", "adaptive_icon_shape",
            "adaptiveIconShape", "sl_icon_shape"
        )?.let { rawShape ->
            parseExternalIconShape(rawShape)?.let { shape ->
                updated = updated.copy(iconShape = shape)
                appliedCount++
            }
        }
        boolVal("adaptiveIcons", "adaptive_icons", "adaptive_icons_reshape", "reshape_legacy_icons")?.let { adaptive ->
            updated = updated.copy(adaptiveIcons = adaptive)
            appliedCount++
        }
        boolVal("dynamicColors", "dynamic_colors", "ambient_theme", "ambientTheme", "wallpaper_theme", "adaptive_to_wallpaper")?.let { dyn ->
            updated = updated.copy(dynamicColors = dyn)
            appliedCount++
        }
        boolVal("monochromeThemedIcons", "pref_themed_icons", "pref_themedIcons", "monochromeIcons", "themed_icons")?.let { mono ->
            updated = updated.copy(monochromeThemedIcons = mono)
            appliedCount++
        }

        // 8. Theme mode & Folders
        strVal("themeMode", "pref_theme", "pref_launcherTheme", "theme_mode", "theme", "night_mode", "night_mode_mode")?.let { rawTheme ->
            parseExternalThemeMode(rawTheme)?.let { mode ->
                updated = updated.copy(themeMode = mode)
                appliedCount++
            }
        }
        boolVal("dark_theme", "night_mode_enabled")?.let { dark ->
            updated = updated.copy(themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT)
            appliedCount++
        }
        strVal("folderShape", "pref_folder_shape", "pref_folderShape", "folder_shape")?.let { rawFShape ->
            parseExternalFolderShape(rawFShape)?.let { fShape ->
                updated = updated.copy(folderShape = fShape)
                appliedCount++
            }
        }
        floatVal("folderCornerRadiusDp", "folder_corner_radius", "pref_folder_corner_radius")?.let { rad ->
            updated = updated.copy(folderCornerRadiusDp = rad.coerceIn(0f, 44f))
            appliedCount++
        }
        intVal("folderColumns", "pref_folder_columns", "pref_folderColumns", "folder_grid_columns", "folder_grid_cols", "folder_columns")?.let { fCols ->
            updated = updated.copy(folderColumns = fCols.coerceIn(2, 4))
            appliedCount++
        }
        intVal("folderRows", "folder_grid_rows", "folder_rows")?.let { fRows ->
            updated = updated.copy(folderRows = fRows.coerceIn(2, 5))
            appliedCount++
        }
        boolVal("showFolderLabels", "folder_show_labels", "show_folder_labels")?.let { fLabels ->
            updated = updated.copy(showFolderLabels = fLabels)
            appliedCount++
        }

        // 9. Search bar & Feed & Gestures
        strVal("searchBarPosition", "search_bar_placement", "search_bar_position")?.let { posRaw ->
            parseExternalSearchBarPosition(posRaw)?.let { pos ->
                updated = updated.copy(searchBarPosition = pos)
                appliedCount++
            }
        }
        boolVal("pref_show_search_bar", "pref_searchBar", "desktop_search_bar", "search_bar")?.let { showSearch ->
            updated = updated.copy(
                searchBarPosition = if (showSearch) SearchBarPosition.BOTTOM_DOCK else SearchBarPosition.HIDDEN
            )
            appliedCount++
        }
        boolVal("discoverEnabled", "pref_enable_feed", "pref_enableMinusOne", "enableFeed", "feed_enabled", "google_discover", "enable_google_now", "google_feed")?.let { feed ->
            updated = updated.copy(discoverEnabled = feed)
            appliedCount++
        }
        strVal("swipeDownAction", "pref_swipe_down_action", "gesture_swipe_down", "swipe_down")?.let { sd ->
            updated = updated.copy(swipeDownAction = normalizeGestureAction(sd, currentSettings.swipeDownAction))
            appliedCount++
        }
        strVal("doubleTapAction", "pref_double_tap_action", "gesture_double_tap", "double_tap")?.let { dt ->
            updated = updated.copy(doubleTapAction = normalizeGestureAction(dt, currentSettings.doubleTapAction))
            appliedCount++
        }
        strVal("swipeUpAction", "pref_swipe_up_action", "gesture_swipe_up", "swipe_up")?.let { su ->
            updated = updated.copy(swipeUpAction = normalizeGestureAction(su, currentSettings.swipeUpAction))
            appliedCount++
        }

        val primaryJsonRoot = rawJsonRoots.maxByOrNull { it.length() }
        val dockKeys = extraDockKeys?.takeIf { it.isNotEmpty() }
            ?: extractDockKeysFromBackup(entries, primaryJsonRoot, installedApps)
        val jsonHomeItems = ExternalBackupLayoutExtractor.extractFromJsonObjects(
            roots = rawJsonRoots,
            entries = entries,
            installedApps = installedApps,
            gridCols = updated.gridColumns,
            gridRows = updated.gridRows,
            matchApp = ::matchAppFromIntentOrPackage
        ).takeIf { it.isNotEmpty() }
        val restoredHomeItems = jsonHomeItems ?: extraHomeItems

        if (appliedCount == 0 && dockKeys.isNullOrEmpty() && restoredHomeItems.isNullOrEmpty()) {
            return Result.failure(
                IllegalArgumentException("No compatible ${source.displayName} settings were found in this backup")
            )
        }

        val summary = buildRestoreSummary(
            source = source,
            settings = updated,
            dockKeys = dockKeys,
            homeItems = restoredHomeItems
        )

        return Result.success(
            ExternalLauncherRestoreResult(
                sourceLauncher = source,
                restoredSettings = updated,
                restoredDockKeys = dockKeys,
                restoredHomeItems = restoredHomeItems,
                appliedSettingCount = appliedCount.coerceAtLeast(
                    if (!dockKeys.isNullOrEmpty() || !restoredHomeItems.isNullOrEmpty()) 1 else 0
                ),
                summary = summary
            )
        )
    }

    private fun buildRestoreSummary(
        source: BackupSourceLauncher,
        settings: FixelSettingsState,
        dockKeys: List<String>?,
        homeItems: List<HomeItem>?
    ): String {
        val folderCount = homeItems?.count { it is HomeFolderItem } ?: 0
        val iconCount = homeItems?.count { it is HomeAppItem } ?: 0
        return buildString {
            append("Restored ${source.displayName} (${settings.gridColumns}×${settings.gridRows} grid")
            if (folderCount > 0) append(", $folderCount folder${if (folderCount == 1) "" else "s"}")
            if (iconCount > 0) append(", $iconCount icon${if (iconCount == 1) "" else "s"}")
            if (!dockKeys.isNullOrEmpty()) append(", ${dockKeys.size} dock apps")
            else if (settings.dockEnabled) append(", ${settings.dockIconCount} dock icons")
            append(")")
        }
    }

    private fun extractDockKeysFromBackup(
        entries: Map<String, Any?>,
        rawJsonRoot: JSONObject?,
        installedApps: List<AppInfo>
    ): List<String>? {
        if (installedApps.isEmpty()) return null
        val jsonScopes = buildList {
            rawJsonRoot?.let { add(it) }
            rawJsonRoot?.optJSONObject("preferences")?.let { add(it) }
            rawJsonRoot?.optJSONObject("desktop")?.let { add(it) }
            rawJsonRoot?.optJSONObject("workspace")?.let { add(it) }
            rawJsonRoot?.optJSONObject("layout")?.let { add(it) }
            rawJsonRoot?.optJSONObject("home")?.let { add(it) }
            rawJsonRoot?.optJSONObject("homeScreen")?.let { add(it) }
        }
        val dedicatedDockKeys = listOf(
            "dockApps", "pref_dock_apps", "hotseatApps", "hotseat", "dock_apps",
            "dock", "dockItems", "dock_items"
        )
        for (key in dedicatedDockKeys) {
            for (scope in jsonScopes) {
                val arr = scope.optJSONArray(key) ?: continue
                val matched = extractMatchedAppKeys(arr, installedApps)
                if (!matched.isNullOrEmpty()) return matched
            }
            val raw = entries[key]?.toString()
            if (!raw.isNullOrBlank() && raw.startsWith("[")) {
                val arrFromMap = runCatching { JSONArray(raw) }.getOrNull()
                val matched = extractMatchedAppKeys(arrFromMap, installedApps)
                if (!matched.isNullOrEmpty()) return matched
            }
        }
        // Fallback: inspect favorites/items arrays strictly for container == -101 (dock/hotseat) entries
        val mixedArrayKeys = listOf("favorites", "items", "shortcuts", "homeItems")
        val dockPairs = mutableListOf<Pair<Int, String>>()
        for (scope in jsonScopes) {
            for (key in mixedArrayKeys) {
                val arr = scope.optJSONArray(key) ?: continue
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val containerRaw = obj.opt("container")
                    val isDockContainer = when (containerRaw) {
                        is Number -> containerRaw.toInt() == -101
                        is String -> containerRaw.trim().equals("-101") ||
                            containerRaw.trim().equals("hotseat", ignoreCase = true) ||
                            containerRaw.trim().equals("dock", ignoreCase = true)
                        else -> false
                    }
                    if (!isDockContainer) continue
                    val token = obj.optString("component")
                        .ifBlank { obj.optString("componentKey") }
                        .ifBlank { obj.optString("intent") }
                        .ifBlank { obj.optString("uri") }
                        .ifBlank { obj.optString("packageName") }
                        .ifBlank { obj.optString("package") }
                    val matched = matchAppFromIntentOrPackage(token, installedApps) ?: continue
                    val order = obj.optInt("cellX", obj.optInt("screen", obj.optInt("rank", i)))
                    dockPairs.add(order to matched.componentKey)
                }
            }
        }
        return dockPairs.sortedBy { it.first }.map { it.second }.distinct().takeIf { it.isNotEmpty() }
    }

    private fun extractMatchedAppKeys(
        arr: JSONArray?,
        installedApps: List<AppInfo>
    ): List<String>? {
        if (arr == null || arr.length() == 0 || installedApps.isEmpty()) return null
        val matched = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val itemObj = arr.optJSONObject(i)
            val token = if (itemObj != null) {
                itemObj.optString("component")
                    .ifBlank { itemObj.optString("componentKey") }
                    .ifBlank { itemObj.optString("intent") }
                    .ifBlank { itemObj.optString("uri") }
                    .ifBlank { itemObj.optString("packageName") }
                    .ifBlank { itemObj.optString("package") }
            } else {
                arr.optString(i, "")
            }
            matchAppFromIntentOrPackage(token, installedApps)?.let { app ->
                if (app.componentKey !in matched) matched.add(app.componentKey)
            }
        }
        return matched.takeIf { it.isNotEmpty() }
    }

    private fun matchAppFromIntentOrPackage(
        rawToken: String,
        installedApps: List<AppInfo>
    ): AppInfo? {
        if (rawToken.isBlank()) return null
        installedApps.find { it.componentKey.equals(rawToken, ignoreCase = true) }?.let { return it }
        installedApps.find { it.packageName.equals(rawToken, ignoreCase = true) }?.let { return it }
        // Match component=pkg/cls inside Android #Intent URIs
        val componentMatch = Regex("component=([^/;\\s]+)/([^;\\s]+)").find(rawToken)
        if (componentMatch != null) {
            val pkg = componentMatch.groupValues[1]
            installedApps.find { it.packageName.equals(pkg, ignoreCase = true) }?.let { return it }
        }
        val pkgGuess = rawToken.substringBefore('/').trim()
        if (pkgGuess.contains('.')) {
            installedApps.find { it.packageName.equals(pkgGuess, ignoreCase = true) }?.let { return it }
        }
        return null
    }

    private fun normalizeIconSizeDp(raw: Float): Float = when {
        raw in 0.45f..2.2f -> (56f * raw).coerceIn(36f, 68f)
        raw in 70f..170f -> (56f * (raw / 100f)).coerceIn(36f, 68f)
        else -> raw.coerceIn(36f, 68f)
    }

    private fun normalizePaddingDp(raw: Float, range: ClosedFloatingPointRange<Float>): Float = when {
        raw in 0f..4f -> (raw * 6f).coerceIn(range.start, range.endInclusive)
        else -> raw.coerceIn(range.start, range.endInclusive)
    }

    private fun resolvePackIdFromExternal(
        rawPack: String,
        availablePacks: List<IconPackInfo>
    ): String {
        val normalized = rawPack.trim().lowercase()
        availablePacks.find {
            it.id.equals(rawPack, ignoreCase = true) ||
                it.packageName?.equals(rawPack, ignoreCase = true) == true ||
                it.label.equals(rawPack, ignoreCase = true)
        }?.let { return it.id }

        return when {
            normalized.contains("lawnicon") -> "lawnicons"
            normalized.contains("delta") -> "delta_minimal"
            normalized.contains("borealis") -> "borealis"
            normalized.contains("pix") -> "pix_material"
            normalized.contains("fixel") -> "fixel_adaptive"
            normalized == "system" || normalized == "default" || normalized.contains("system_default") -> "system_default"
            else -> FixelSettingsPrefsCodec.normalizePackId(rawPack)
        }
    }

    internal fun parseExternalIconShape(raw: String): IconShape? {
        val lower = raw.trim().lowercase()
        return when {
            lower.contains("system") || lower == "default" || lower == "original" -> IconShape.SYSTEM
            lower.contains("circle") || lower == "round" -> IconShape.CIRCLE
            lower.contains("squircle") || lower.contains("pebble") -> IconShape.SQUIRCLE
            lower.contains("rounded") || lower.contains("square") -> IconShape.ROUNDED_SQUARE
            lower.contains("tear") -> IconShape.TEARDROP
            lower.contains("hex") -> IconShape.HEXAGON
            else -> null
        }
    }

    private fun parseExternalFolderShape(raw: String): FolderShape? {
        val lower = raw.trim().lowercase()
        return when {
            lower.contains("circle") || lower == "round" -> FolderShape.CIRCLE
            lower.contains("squircle") -> FolderShape.SQUIRCLE
            lower.contains("rect") || lower.contains("pill") -> FolderShape.ROUNDED_RECTANGLE
            lower.contains("rounded") -> FolderShape.ROUNDED_SQUARE
            lower == "square" || lower == "grid" -> FolderShape.SQUARE
            else -> null
        }
    }

    private fun parseExternalThemeMode(raw: String): ThemeMode? {
        val lower = raw.trim().lowercase()
        return when {
            lower == "light" || lower == "day" || lower == "0" -> ThemeMode.LIGHT
            lower == "dark" || lower == "night" || lower == "always_dark" || lower == "1" -> ThemeMode.DARK
            lower.contains("system") || lower.contains("auto") || lower.contains("follow") || lower == "2" -> ThemeMode.SYSTEM
            else -> null
        }
    }

    private fun parseExternalSearchBarPosition(raw: String): SearchBarPosition? {
        val lower = raw.trim().lowercase()
        return when {
            lower.contains("top") || lower.contains("header") -> SearchBarPosition.TOP_HEADER
            lower.contains("dock") || lower.contains("bottom") || lower.contains("persistent") -> SearchBarPosition.BOTTOM_DOCK
            lower.contains("none") || lower.contains("hidden") || lower.contains("off") -> SearchBarPosition.HIDDEN
            else -> null
        }
    }

    private fun normalizeGestureAction(raw: String, fallback: String): String {
        val lower = raw.trim().lowercase()
        return when {
            lower.contains("notif") || lower.contains("quick") || lower.contains("expand_notifications") -> "Expand Quick Settings"
            lower.contains("drawer") || lower.contains("app_drawer") -> "Open App Drawer"
            lower.contains("search") -> "Open App Search"
            lower.contains("lock") || lower.contains("sleep") -> "Toggle Search"
            lower.contains("overview") || lower.contains("recent") -> "Open Overview"
            lower.contains("lens") -> "Google Lens"
            lower.contains("none") || lower.contains("nothing") || lower == "disabled" -> "Do Nothing"
            else -> if (raw.length in 2..36) raw else fallback
        }
    }

    private fun findEntryCaseInsensitive(entries: Map<String, Any?>, key: String): Any? {
        entries[key]?.let { return it }
        return entries.entries.firstOrNull { it.key.equals(key, ignoreCase = true) }?.value
    }

    private fun flattenJsonObject(obj: JSONObject, out: MutableMap<String, Any?>) {
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = obj.opt(key)
            when (value) {
                is JSONObject -> flattenJsonObject(value, out)
                is JSONArray -> if (!out.containsKey(key) || value.length() > 0) out[key] = value.toString()
                JSONObject.NULL -> Unit
                null -> Unit
                else -> out[key] = value
            }
        }
    }

    private fun parseSharedPrefsXml(xml: String): Map<String, Any?>? = runCatching {
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(xml))
        val map = mutableMapOf<String, Any?>()
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                val tag = parser.name
                val nameAttr = parser.getAttributeValue(null, "name")
                if (!nameAttr.isNullOrBlank()) {
                    when (tag) {
                        "int", "long" -> {
                            parser.getAttributeValue(null, "value")?.toLongOrNull()?.let {
                                map[nameAttr] = it
                            }
                        }
                        "float" -> {
                            parser.getAttributeValue(null, "value")?.toFloatOrNull()?.let {
                                map[nameAttr] = it
                            }
                        }
                        "boolean" -> {
                            parser.getAttributeValue(null, "value")?.toBooleanStrictOrNull()?.let {
                                map[nameAttr] = it
                            }
                        }
                        "string" -> {
                            val valAttr = parser.getAttributeValue(null, "value")
                            val textVal = valAttr ?: runCatching { parser.nextText() }.getOrNull()
                            if (textVal != null) map[nameAttr] = textVal
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        map
    }.getOrNull()

    private fun parseKeyValueLines(raw: String): Map<String, Any?> {
        val map = mutableMapOf<String, Any?>()
        raw.lineSequence().forEach { line ->
            val clean = line.trim()
            if (clean.isEmpty() || clean.startsWith("#") || clean.startsWith("//")) return@forEach
            val idx = clean.indexOf('=')
            if (idx > 0) {
                val k = clean.substring(0, idx).trim()
                val v = clean.substring(idx + 1).trim()
                if (k.isNotEmpty() && v.isNotEmpty()) {
                    map[k] = v
                }
            }
        }
        return map
    }
}
