package com.example.screens.tools.tasbih

import com.example.screens.tools.tasbih.data.TasbihDailySummary
import com.example.screens.tools.tasbih.data.TasbihSessionEntity
import com.example.screens.tools.tasbih.data.TasbihSessionStatus
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Pure helper functions for grouping Tasbih sessions by local date and formatting
 * session timestamps cleanly without merging any session rows.
 */
object TasbihHistoryHelper {

    /**
     * Groups individual sessions by `sessionDate` (newest date first).
     * Sessions within each date stay separate and sorted newest start time first.
     */
    fun buildDailyHistoryGroups(
        sessions: List<TasbihSessionEntity>,
        dbSummaries: List<TasbihDailySummary> = emptyList()
    ): List<TasbihDailyHistoryGroup> {
        val summaryByDate = dbSummaries.associateBy { it.sessionDate }
        return sessions
            .groupBy { it.sessionDate }
            .entries
            .sortedByDescending { it.key }
            .map { (dateKey, dateSessions) ->
                val sortedSessions = dateSessions.sortedWith(
                    compareByDescending<TasbihSessionEntity> { it.startedAt }
                        .thenByDescending { it.id }
                )
                val summary = summaryByDate[dateKey]
                val totalCounts = summary?.totalCounts ?: sortedSessions.sumOf { it.currentCount.toLong() }
                val sessionCount = summary?.sessionCount ?: sortedSessions.size
                val completedCount = sortedSessions.count {
                    TasbihSessionStatus.fromName(it.status) == TasbihSessionStatus.COMPLETED
                }
                val unfinishedCount = sortedSessions.count {
                    TasbihSessionStatus.fromName(it.status) == TasbihSessionStatus.ACTIVE
                }
                val resetCount = sortedSessions.count {
                    TasbihSessionStatus.fromName(it.status) == TasbihSessionStatus.RESET
                }
                TasbihDailyHistoryGroup(
                    sessionDate = dateKey,
                    totalCounts = totalCounts,
                    sessionCount = sessionCount,
                    completedCount = completedCount,
                    unfinishedCount = unfinishedCount,
                    resetCount = resetCount,
                    sessions = sortedSessions
                )
            }
    }

    fun formatSessionDateLabel(
        sessionDate: String,
        locale: Locale = Locale.getDefault()
    ): String {
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
            }
            val date = parser.parse(sessionDate) ?: return sessionDate
            DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(date)
        }.getOrDefault(sessionDate)
    }

    fun formatTime(
        epochMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.getDefault()
    ): String {
        return DateFormat.getTimeInstance(DateFormat.SHORT, locale).apply {
            this.timeZone = timeZone
        }.format(Date(epochMillis))
    }

    fun formatDateTime(
        epochMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.getDefault()
    ): String {
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale).apply {
            this.timeZone = timeZone
        }.format(Date(epochMillis))
    }
}
