package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.jalali.IranianHolidaysCatalog
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AppVisualTheme
import com.example.domain.model.AttendanceRecord
import com.example.ui.DashboardUiState
import com.example.ui.components.AttendanceRecordCard
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.theme.LocalKarbanThemeSpec
import com.example.ui.theme.karbanCardBorder

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onQuickAddAttendance: (JalaliDate) -> Unit,
    onQuickAddLeave: (JalaliDate) -> Unit,
    onEditRecord: (AttendanceRecord) -> Unit,
    onDeleteRecord: (Long) -> Unit,
    onEnableDemoMode: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenPrayerTimes: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDeleteRecord by remember { mutableStateOf<AttendanceRecord?>(null) }

    pendingDeleteRecord?.let { target ->
        ConfirmActionDialog(
            title = "حذف رکورد",
            message = "آیا از حذف ثبت تاریخ ${target.date.format(uiState.settings.dateFormat)} مطمئن هستید؟ این عملیات قابل بازگشت نیست.",
            onConfirm = {
                onDeleteRecord(target.id)
                pendingDeleteRecord = null
            },
            onDismiss = { pendingDeleteRecord = null }
        )
    }

    val spec = LocalKarbanThemeSpec.current
    val summary = uiState.currentMonthSummary
    val monthTitle = "${JalaliDate.MONTH_NAMES[uiState.today.month - 1]} ${PersianFormatters.toPersianDigits(uiState.today.year)}"
    val todayHolidayInfo = remember(uiState.today) {
        IranianHolidaysCatalog.evaluateDay(uiState.today, customHolidayTitle = null)
    }
    val hasTodayRecord = remember(summary.records, uiState.today) {
        summary.records.any { it.date == uiState.today }
    }
    val recentRecords = remember(summary.records) {
        summary.records.sortedWith(
            compareByDescending<AttendanceRecord> { it.date }.thenByDescending { it.id }
        ).take(10)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(spec.contentPadding),
        verticalArrangement = Arrangement.spacedBy(spec.sectionSpacing)
    ) {
        when (spec.visualTheme) {
            AppVisualTheme.MODERN_STUDIO -> {
                item {
                    ModernStudioTodayCard(
                        uiState = uiState,
                        todayHolidayInfo = todayHolidayInfo,
                        hasTodayRecord = hasTodayRecord,
                        onQuickAddAttendance = onQuickAddAttendance,
                        onQuickAddLeave = onQuickAddLeave,
                        onOpenCalendar = onOpenCalendar
                    )
                }

                item {
                    ModernStudioBentoOverview(uiState = uiState)
                }

                uiState.todayPrayerTimes?.let { prayer ->
                    item {
                        CompactPrayerStripCard(
                            prayer = prayer,
                            onOpenPrayerTimes = onOpenPrayerTimes
                        )
                    }
                }

                if (uiState.totalRecordCount == 0) {
                    item {
                        DashboardEmptyCard(
                            today = uiState.today,
                            onQuickAddAttendance = onQuickAddAttendance,
                            onEnableDemoMode = onEnableDemoMode
                        )
                    }
                } else {
                    item {
                        Text(
                            text = "ثبت‌های اخیر این ماه",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (recentRecords.isEmpty()) {
                        item { EmptyMonthMessageCard() }
                    } else {
                        items(recentRecords, key = { it.id }) { record ->
                            AttendanceRecordCard(
                                record = record,
                                dateFormat = uiState.settings.dateFormat,
                                onEdit = { onEditRecord(record) },
                                onDeleteRequest = { pendingDeleteRecord = record }
                            )
                        }
                    }
                }
            }

            AppVisualTheme.CLASSIC_NAVY -> {
                item {
                    ClassicHeroCard(
                        uiState = uiState,
                        todayHolidayInfo = todayHolidayInfo,
                        onQuickAddAttendance = onQuickAddAttendance,
                        onQuickAddLeave = onQuickAddLeave,
                        onOpenCalendar = onOpenCalendar
                    )
                }

                uiState.todayPrayerTimes?.let { prayer ->
                    item {
                        ClassicFullPrayerCard(
                            prayer = prayer,
                            onOpenPrayerTimes = onOpenPrayerTimes
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "خلاصه عملکرد $monthTitle",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${PersianFormatters.toPersianDigits(summary.attendanceDays)} روز حضور",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                item {
                    val kpis = buildDashboardKpis(uiState)
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val columns = if (maxWidth >= 560.dp) 3 else 2
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            kpis.chunked(columns).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        DashboardKpiCard(item = item, modifier = Modifier.weight(1f))
                                    }
                                    repeat(columns - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                if (uiState.totalRecordCount == 0) {
                    item {
                        DashboardEmptyCard(
                            today = uiState.today,
                            onQuickAddAttendance = onQuickAddAttendance,
                            onEnableDemoMode = onEnableDemoMode
                        )
                    }
                } else {
                    item {
                        Text(
                            text = "ثبت‌های اخیر این ماه",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (recentRecords.isEmpty()) {
                        item { EmptyMonthMessageCard() }
                    } else {
                        items(recentRecords, key = { it.id }) { record ->
                            AttendanceRecordCard(
                                record = record,
                                dateFormat = uiState.settings.dateFormat,
                                onEdit = { onEditRecord(record) },
                                onDeleteRequest = { pendingDeleteRecord = record }
                            )
                        }
                    }
                }
            }

            AppVisualTheme.WARM_PAPER -> {
                item {
                    WarmPaperAgendaBanner(
                        uiState = uiState,
                        todayHolidayInfo = todayHolidayInfo,
                        onQuickAddAttendance = onQuickAddAttendance,
                        onQuickAddLeave = onQuickAddLeave,
                        onOpenCalendar = onOpenCalendar
                    )
                }

                if (uiState.totalRecordCount == 0) {
                    item {
                        DashboardEmptyCard(
                            today = uiState.today,
                            onQuickAddAttendance = onQuickAddAttendance,
                            onEnableDemoMode = onEnableDemoMode
                        )
                    }
                } else {
                    item {
                        Text(
                            text = "دفتر ترددهای اخیر ($monthTitle)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (recentRecords.isEmpty()) {
                        item { EmptyMonthMessageCard() }
                    } else {
                        items(recentRecords, key = { it.id }) { record ->
                            AttendanceRecordCard(
                                record = record,
                                dateFormat = uiState.settings.dateFormat,
                                onEdit = { onEditRecord(record) },
                                onDeleteRequest = { pendingDeleteRecord = record }
                            )
                        }
                    }
                }

                item {
                    val extraKpis = buildDashboardKpis(uiState).let { listOf(it[2], it[3], it[5]) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        extraKpis.forEach { item ->
                            DashboardKpiCard(item = item, modifier = Modifier.weight(1f))
                        }
                    }
                }

                uiState.todayPrayerTimes?.let { prayer ->
                    item {
                        CompactPrayerStripCard(
                            prayer = prayer,
                            onOpenPrayerTimes = onOpenPrayerTimes
                        )
                    }
                }
            }

            AppVisualTheme.COMPACT_FOCUS -> {
                item {
                    CompactFocusHeaderAndCarousel(
                        uiState = uiState,
                        onQuickAddAttendance = onQuickAddAttendance,
                        onQuickAddLeave = onQuickAddLeave,
                        onOpenCalendar = onOpenCalendar
                    )
                }

                if (uiState.totalRecordCount == 0) {
                    item {
                        DashboardEmptyCard(
                            today = uiState.today,
                            onQuickAddAttendance = onQuickAddAttendance,
                            onEnableDemoMode = onEnableDemoMode
                        )
                    }
                } else {
                    item {
                        Text(
                            text = "خط زمانی فعالیت‌های $monthTitle",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (recentRecords.isEmpty()) {
                        item { EmptyMonthMessageCard() }
                    } else {
                        items(recentRecords, key = { it.id }) { record ->
                            CompactTimelineRecordRow(
                                record = record,
                                dateFormat = uiState.settings.dateFormat,
                                onEdit = { onEditRecord(record) }
                            )
                        }
                    }
                }

                uiState.todayPrayerTimes?.let { prayer ->
                    item {
                        CompactPrayerStripCard(
                            prayer = prayer,
                            onOpenPrayerTimes = onOpenPrayerTimes
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun EmptyMonthMessageCard() {
    val spec = LocalKarbanThemeSpec.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(spec.cardRadius),
        border = karbanCardBorder(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "در ماه جاری هنوز موردی ثبت نشده است.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}
