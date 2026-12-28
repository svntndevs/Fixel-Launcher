package com.example.data

import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import kotlin.math.max
import kotlin.math.roundToInt

data class WallpaperFolderScanResult(
    val folderName: String? = null,
    val imageUris: List<String> = emptyList(),
    val skippedCount: Int = 0,
    val permissionValid: Boolean = true,
    val errorMessage: String? = null,
    val scanSucceeded: Boolean = true
)

data class WallpaperRotationOutcome(
    val success: Boolean,
    val appliedUri: String? = null,
    val appliedIndex: Int = -1,
    val refreshedUris: List<String> = emptyList(),
    val folderName: String? = null,
    val permissionValid: Boolean = true,
    val errorMessage: String? = null
)

/**
 * Storage Access Framework (SAF) folder importer and Android WallpaperManager helper.
 * Uses only ACTION_OPEN_DOCUMENT_TREE persistable URI grants (no broad storage permissions).
 * Random rotation sets the Home screen wallpaper via WallpaperManager.FLAG_SYSTEM.
 */
object WallpaperFolderManager {

    private const val PREFS_WALLPAPER_SYNC = "fixel_system_wallpaper_sync"
    private const val KEY_LAST_SIGNATURE = "last_applied_signature"

    fun buildWallpaperSyncSignature(
        presetId: String?,
        customUri: String?,
        darkenEnabled: Boolean,
        darkTransparency: Float
    ): String {
        val alphaPct = if (darkenEnabled) {
            (darkTransparency.coerceIn(0f, 0.90f) * 100f).roundToInt()
        } else {
            0
        }
        val source = if (!customUri.isNullOrBlank()) {
            "uri:$customUri"
        } else {
            "preset:${presetId ?: "wallpaper_fixel_default"}"
        }
        return "$source|dark:$alphaPct"
    }

    fun getLastAppliedSignature(context: Context): String? = runCatching {
        context.getSharedPreferences(PREFS_WALLPAPER_SYNC, Context.MODE_PRIVATE)
            .getString(KEY_LAST_SIGNATURE, null)
    }.getOrNull()

    fun saveLastAppliedSignature(context: Context, signature: String) {
        runCatching {
            context.getSharedPreferences(PREFS_WALLPAPER_SYNC, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_SIGNATURE, signature)
                .apply()
        }
    }

    private fun compositeDarkenScrimIfNeeded(
        source: Bitmap,
        darkenEnabled: Boolean,
        darkTransparency: Float
    ): Bitmap {
        val alpha = if (darkenEnabled) darkTransparency.coerceIn(0f, 0.90f) else 0f
        if (alpha <= 0.005f) return source
        val copy = source.copy(Bitmap.Config.ARGB_8888, true) ?: return source
        val canvas = Canvas(copy)
        val scrimAlpha = (alpha * 255f).roundToInt().coerceIn(0, 230)
        canvas.drawColor(Color.argb(scrimAlpha, 0, 0, 0))
        return copy
    }

    fun applyDrawableWallpaper(
        context: Context,
        drawableRes: Int,
        darkenEnabled: Boolean = false,
        darkTransparency: Float = 0f,
        signature: String? = null
    ): Result<Unit> = runCatching {
        val wallpaperManager = WallpaperManager.getInstance(context)
        val dm = context.resources.displayMetrics
        val targetMaxDimen = maxOf(
            wallpaperManager.desiredMinimumWidth,
            wallpaperManager.desiredMinimumHeight,
            dm.widthPixels,
            dm.heightPixels
        ).coerceIn(1080, 2200)

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, drawableRes, boundsOpts)
        val maxSide = max(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
        var sampleSize = 1
        while (maxSide / (sampleSize * 2) >= targetMaxDimen) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeResource(context.resources, drawableRes, decodeOpts)
            ?: error("Could not decode preset wallpaper resource")
        val finalBitmap = compositeDarkenScrimIfNeeded(decoded, darkenEnabled, darkTransparency)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                wallpaperManager.setBitmap(
                    finalBitmap,
                    null,
                    true,
                    WallpaperManager.FLAG_SYSTEM
                )
            } else {
                wallpaperManager.setBitmap(finalBitmap)
            }
            if (!signature.isNullOrBlank()) {
                saveLastAppliedSignature(context, signature)
            }
        } finally {
            if (finalBitmap !== decoded && !finalBitmap.isRecycled) finalBitmap.recycle()
            if (!decoded.isRecycled) decoded.recycle()
        }
    }

    fun persistTreePermission(context: Context, treeUri: Uri): Boolean {
        return runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            true
        }.getOrElse {
            hasPersistedReadPermission(context, treeUri)
        }
    }

    fun releaseTreePermission(context: Context, treeUriString: String?) {
        if (treeUriString.isNullOrBlank()) return
        runCatching {
            val uri = Uri.parse(treeUriString)
            context.contentResolver.releasePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }

    fun hasPersistedReadPermission(context: Context, treeUri: Uri): Boolean {
        return runCatching {
            context.contentResolver.persistedUriPermissions.any { perm ->
                perm.uri == treeUri && perm.isReadPermission
            }
        }.getOrDefault(false)
    }

    fun scanFolderImages(context: Context, treeUriString: String): WallpaperFolderScanResult {
        val treeUri = runCatching { Uri.parse(treeUriString) }.getOrNull()
            ?: return WallpaperFolderScanResult(
                permissionValid = false,
                errorMessage = "Invalid wallpaper folder URI"
            )

        return try {
            val contentResolver = context.contentResolver
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)

            var folderName: String? = treeUri.lastPathSegment?.substringAfterLast(':')?.ifBlank { null }
            runCatching {
                contentResolver.query(
                    rootDocUri,
                    arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                        if (nameIdx >= 0) {
                            cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let {
                                folderName = it
                            }
                        }
                    }
                }
            }

            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE
            )

            val uniqueUris = linkedSetOf<String>()
            var skipped = 0

            val cursor = contentResolver.query(childrenUri, projection, null, null, null)
                ?: return WallpaperFolderScanResult(
                    folderName = folderName,
                    permissionValid = false,
                    errorMessage = "Unable to read wallpaper folder. Please select it again."
                )

            cursor.use { c ->
                val idIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = c.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)

                while (c.moveToNext()) {
                    val docId = if (idIdx >= 0) c.getString(idIdx) else null
                    if (docId.isNullOrBlank()) continue
                    val displayName = if (nameIdx >= 0) c.getString(nameIdx) else null
                    val mimeType = if (mimeIdx >= 0) c.getString(mimeIdx) else null
                    val fileSize = if (sizeIdx >= 0 && !c.isNull(sizeIdx)) c.getLong(sizeIdx) else -1L

                    if (!WallpaperRotationPlanner.isSupportedWallpaperDocument(displayName, mimeType)) {
                        continue
                    }
                    if (fileSize == 0L) {
                        skipped += 1
                        continue
                    }

                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    uniqueUris.add(docUri.toString())
                }
            }

            val urisList = uniqueUris.toList()
            val errorMsg = if (urisList.isEmpty()) {
                "No supported readable images (JPG, PNG, WebP, GIF) found in folder"
            } else {
                null
            }

            WallpaperFolderScanResult(
                folderName = folderName,
                imageUris = urisList,
                skippedCount = skipped,
                permissionValid = true,
                errorMessage = errorMsg
            )
        } catch (_: SecurityException) {
            WallpaperFolderScanResult(
                permissionValid = false,
                errorMessage = "Folder access permission was revoked. Re-select your wallpaper folder."
            )
        } catch (t: Throwable) {
            WallpaperFolderScanResult(
                permissionValid = true,
                errorMessage = t.localizedMessage ?: "Failed to read wallpaper folder",
                scanSucceeded = false
            )
        }
    }

    fun isReadableImageUri(context: Context, uri: Uri): Boolean {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeStream(stream, null, opts)
                opts.outWidth > 0 && opts.outHeight > 0
            } ?: false
        }.getOrDefault(false)
    }

    fun applyHomeWallpaper(
        context: Context,
        uriString: String,
        darkenEnabled: Boolean = false,
        darkTransparency: Float = 0f,
        signature: String? = null
    ): Result<Unit> = runCatching {
        val uri = Uri.parse(uriString)
        val wallpaperManager = WallpaperManager.getInstance(context)
        val dm = context.resources.displayMetrics
        val targetMaxDimen = maxOf(
            wallpaperManager.desiredMinimumWidth,
            wallpaperManager.desiredMinimumHeight,
            dm.widthPixels,
            dm.heightPixels
        ).coerceIn(1080, 2200)

        val sampled = decodeSampledWallpaperBitmap(context, uri, targetMaxDimen)
        if (sampled != null) {
            val finalBitmap = compositeDarkenScrimIfNeeded(sampled, darkenEnabled, darkTransparency)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    wallpaperManager.setBitmap(
                        finalBitmap,
                        null,
                        true,
                        WallpaperManager.FLAG_SYSTEM
                    )
                } else {
                    wallpaperManager.setBitmap(finalBitmap)
                }
                if (!signature.isNullOrBlank()) {
                    saveLastAppliedSignature(context, signature)
                }
            } finally {
                if (finalBitmap !== sampled && !finalBitmap.isRecycled) finalBitmap.recycle()
                if (!sampled.isRecycled) sampled.recycle()
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    wallpaperManager.setStream(
                        stream,
                        null,
                        true,
                        WallpaperManager.FLAG_SYSTEM
                    )
                } else {
                    wallpaperManager.setStream(stream)
                }
                if (!signature.isNullOrBlank()) {
                    saveLastAppliedSignature(context, signature)
                }
            } ?: error("Image file is no longer accessible")
        }
    }

    private fun decodeSampledWallpaperBitmap(
        context: Context,
        uri: Uri,
        maxDimenPx: Int
    ): Bitmap? = runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        val maxSide = max(boundsOpts.outWidth, boundsOpts.outHeight)
        var sampleSize = 1
        while (maxSide / (sampleSize * 2) >= maxDimenPx) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val rotationDegrees = runCatching {
            context.contentResolver.openInputStream(uri)?.use { exifStream ->
                when (ExifInterface(exifStream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)

        val scale = maxDimenPx.toFloat() / max(decoded.width, decoded.height).coerceAtLeast(1)
        if (scale < 0.98f || rotationDegrees != 0f) {
            val matrix = Matrix().apply {
                if (rotationDegrees != 0f) postRotate(rotationDegrees)
                if (scale < 0.98f) postScale(scale, scale)
            }
            val transformed = Bitmap.createBitmap(
                decoded,
                0,
                0,
                decoded.width,
                decoded.height,
                matrix,
                true
            )
            if (transformed != decoded) decoded.recycle()
            transformed
        } else {
            decoded
        }
    }.getOrNull()

    fun decodeSampledThumbnail(context: Context, uriString: String, maxDimenPx: Int = 180): Bitmap? {
        return runCatching {
            val uri = Uri.parse(uriString)
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null
            val maxSide = max(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (maxSide / (sampleSize * 2) >= maxDimenPx) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null
            val scale = maxDimenPx.toFloat() / max(decoded.width, decoded.height).coerceAtLeast(1)
            if (scale < 1f) {
                val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it != decoded) decoded.recycle()
                }
            } else {
                decoded
            }
        }.getOrNull()
    }
}
