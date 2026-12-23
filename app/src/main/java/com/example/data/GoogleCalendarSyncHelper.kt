package com.example.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.example.model.CalendarEventItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object GoogleCalendarSyncHelper {

    fun hasReadCalendarPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun queryGoogleCalendarEvents(
        context: Context,
        preferredAccountEmail: String? = null
    ): List<CalendarEventItem> {
        if (!hasReadCalendarPermission(context)) return emptyList()

        return runCatching {
            val now = System.currentTimeMillis()
            val windowStart = now - 30L * 24L * 60L * 60L * 1000L
            val windowEnd = now + 60L * 24L * 60L * 60L * 1000L

            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, windowStart)
            ContentUris.appendId(builder, windowEnd)

            val projection = arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.ALL_DAY,
                CalendarContract.Calendars.ACCOUNT_TYPE,
                CalendarContract.Calendars.ACCOUNT_NAME,
                CalendarContract.Instances.OWNER_ACCOUNT
            )

            data class RawRow(
                val eventId: Long,
                val title: String,
                val beginMs: Long,
                val allDay: Boolean,
                val accountType: String,
                val accountName: String,
                val ownerAccount: String
            )

            val rows = mutableListOf<RawRow>()
            context.contentResolver.query(
                builder.build(),
                projection,
                "${CalendarContract.Instances.VISIBLE} = 1",
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val idxId = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val idxTitle = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val idxBegin = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val idxAllDay = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                val idxAccType = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_TYPE)
                val idxAccName = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
                val idxOwner = cursor.getColumnIndexOrThrow(CalendarContract.Instances.OWNER_ACCOUNT)

                while (cursor.moveToNext() && rows.size < 200) {
                    val title = cursor.getString(idxTitle).orEmpty().trim()
                    if (title.isEmpty()) continue
                    rows.add(
                        RawRow(
                            eventId = cursor.getLong(idxId),
                            title = title,
                            beginMs = cursor.getLong(idxBegin),
                            allDay = cursor.getInt(idxAllDay) == 1,
                            accountType = cursor.getString(idxAccType).orEmpty(),
                            accountName = cursor.getString(idxAccName).orEmpty(),
                            ownerAccount = cursor.getString(idxOwner).orEmpty()
                        )
                    )
                }
            }

            val googleRows = rows.filter { it.accountType.equals("com.google", ignoreCase = true) }
            val filtered = when {
                !preferredAccountEmail.isNullOrBlank() && googleRows.any {
                    it.accountName.equals(preferredAccountEmail, ignoreCase = true) ||
                        it.ownerAccount.equals(preferredAccountEmail, ignoreCase = true)
                } -> googleRows.filter {
                    it.accountName.equals(preferredAccountEmail, ignoreCase = true) ||
                        it.ownerAccount.equals(preferredAccountEmail, ignoreCase = true)
                }
                googleRows.isNotEmpty() -> googleRows
                else -> rows
            }

            val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val timeFormatter = SimpleDateFormat("h:mm a", Locale.getDefault())

            filtered.map { row ->
                val beginDate = Date(row.beginMs)
                CalendarEventItem(
                    id = "gcal_${row.eventId}_${row.beginMs}",
                    dateIso = dateFormatter.format(beginDate),
                    timeLabel = if (row.allDay) "All day" else timeFormatter.format(beginDate),
                    title = row.title,
                    accentIsGreen = true,
                    isSynced = true
                )
            }
        }.getOrDefault(emptyList())
    }
}
