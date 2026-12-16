package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.MonthlyReportSummary
import com.example.domain.model.RecordType
import com.example.ui.ReportsUiState
import com.example.ui.components.AttendanceRecordCard
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.theme.LocalKarbanThemeSpec
import com.example.ui.theme.StatusAbsence
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusMission
import com.example.ui.theme.StatusOvertime
import com.example.ui.theme.StatusShortage
import com.example.ui.theme.StatusWork
import com.example.ui.theme.karbanCardBorder
import com.example.ui.theme.karbanCardElevation

private enum class ReportFilter(val label: String) {
    ALL("همه"),
    WORK("حضور"),
    LEAVE("مرخصی"),
    ABSENCE("غیبت"),
    MISSION("ماموریت")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(
    uiState: ReportsUiState,
    isProUnlocked: Boolean = false,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onGoCurrentMonth: () -> Unit,
    onExportCsv: (MonthlyReportSummary) -> Unit,
    onEditRecord: (AttendanceRecord) -> Unit,
    onDeleteRecord: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf(ReportFilter.ALL) }
    var pendingDelete by remember { mutableStateOf<AttendanceRecord?>(null) }

    pendingDelete?.let { target ->
        ConfirmActionDialog(
            title = "حذف رکورد",
            message = "آیا از حذف ثبت تاریخ ${target.date.format(uiState.settings.dateFormat)} مطمئن هستید؟",
            onConfirm = {
                onDeleteRecord(target.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }

    val summary = uiState.summary
    val filteredRecords = remember(summary.records, activeFilter) {
        when (activeFilter) {
            ReportFilter.ALL -> summary.records
            ReportFilter.WORK -> summary.records.filter { it.recordType == RecordType.WORK }
            ReportFilter.LEAVE -> summary.records.filter { it.recordType.isLeaveType }
            ReportFilter.ABSENCE -> summary.records.filter { it.recordType.countsAsAbsenceDay }
            ReportFilter.MISSION -> summary.records.filter { it.recordType == RecordType.BUSINESS_TRIP }
        }
    }

    val themeSpec = LocalKarbanThemeSpec.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("reports_screen"),
        contentPadding = PaddingValues(themeSpec.contentPadding),
        verticalArrangement = Arrangement.spacedBy(themeSpec.sectionSpacing)
    ) {
        // Month Switcher + Export CSV
        item {
            Card(
                shape = RoundedCornerShape(themeSpec.cardRadius),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = karbanCardBorder(),
                elevation = karbanCardElevation()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onPrevMonth,
                            modifier = Modifier.testTag("reports_prev_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "ماه قبل"
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "گزارش ${JalaliDate.MONTH_NAMES[uiState.month - 1]} ${PersianFormatters.toPersianDigits(uiState.year)}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = onGoCurrentMonth,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text("ماه جاری", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        IconButton(
                            onClick = onNextMonth,
                            modifier = Modifier.testTag("reports_next_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "ماه بعد"
                            )
                        }
                    }

                    Button(
                        onClick = { onExportCsv(summary) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("خروجی گزارش ماهانه (CSV)")
                    }
                }
            }
        }

        // Monthly Hours & Visual Proportion Bar
        item {
            Card(
                shape = RoundedCornerShape(themeSpec.cardRadius),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = karbanCardBorder(),
                elevation = karbanCardElevation()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "آمار تجمیعی ماه",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SummaryStatTile(
                            label = "مجموع کارکرد",
                            value = PersianFormatters.formatDurationCompact(summary.totalWorkMinutes),
                            color = StatusWork
                        )
                        SummaryStatTile(
                            label = "اضافه‌کاری",
                            value = PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes),
                            color = StatusOvertime
                        )
                        SummaryStatTile(
                            label = "کسری کار",
                            value = PersianFormatters.formatDurationCompact(summary.totalShortageMinutes),
                            color = StatusShortage
                        )
                    }

                    // Visual Canvas proportion bar
                    val totalBar = (summary.totalWorkMinutes + summary.totalOvertimeMinutes + summary.totalShortageMinutes)
                        .coerceAtLeast(1)
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                    ) {
                        drawRoundRect(
                            color = trackColor,
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        val w = size.width
                        val h = size.height
                        if (summary.totalWorkMinutes + summary.totalOvertimeMinutes + summary.totalShortageMinutes > 0) {
                            val workW = (summary.totalWorkMinutes.toFloat() / totalBar) * w
                            val otW = (summary.totalOvertimeMinutes.toFloat() / totalBar) * w
                            val shW = (summary.totalShortageMinutes.toFloat() / totalBar) * w
                            var x = 0f
                            if (workW > 0f) {
                                drawRect(color = StatusWork, topLeft = Offset(x, 0f), size = Size(workW, h))
                                x += workW
                            }
                            if (otW > 0f) {
                                drawRect(color = StatusOvertime, topLeft = Offset(x, 0f), size = Size(otW, h))
                                x += otW
                            }
                            if (shW > 0f) {
                                drawRect(color = StatusShortage, topLeft = Offset(x, 0f), size = Size(shW, h))
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    ReportKeyValueRow(
                        label = "روزهای حضور کاری",
                        value = "${PersianFormatters.toPersianDigits(summary.attendanceDays)} روز",
                        accent = StatusWork
                    )
                    ReportKeyValueRow(
                        label = "روزهای غیبت (موجه / غیرموجه)",
                        value = "${PersianFormatters.toPersianDigits(summary.totalAbsenceDays)} روز (${PersianFormatters.toPersianDigits(summary.authorizedAbsenceDays)} / ${PersianFormatters.toPersianDigits(summary.unauthorizedAbsenceDays)})",
                        accent = StatusAbsence
                    )
                    ReportKeyValueRow(
                        label = "مرخصی استحقاقی",
                        value = "${PersianFormatters.toPersianDigits(summary.annualLeaveDays)} روز",
                        accent = StatusLeave
                    )
                    ReportKeyValueRow(
                        label = "مرخصی استعلاجی",
                        value = "${PersianFormatters.toPersianDigits(summary.medicalLeaveDays)} روز",
                        accent = StatusLeave
                    )
                    ReportKeyValueRow(
                        label = "مجموع مرخصی ساعتی",
                        value = PersianFormatters.formatDurationWords(summary.hourlyLeaveMinutes),
                        accent = StatusLeave
                    )
                    ReportKeyValueRow(
                        label = "ماموریت کاری",
                        value = "${PersianFormatters.toPersianDigits(summary.businessTripDays)} روز",
                        accent = StatusMission
                    )
                }
            }
        }

        if (isProUnlocked) {
            item {
                val avgDailyMinutes = if (summary.attendanceDays > 0) {
                    summary.totalWorkMinutes / summary.attendanceDays
                } else 0
                val netOvertimeBalance = summary.totalOvertimeMinutes - summary.totalShortageMinutes
                Card(
                    shape = RoundedCornerShape(themeSpec.cardRadius),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                    ),
                    border = karbanCardBorder(),
                    elevation = karbanCardElevation(),
                    modifier = Modifier.testTag("reports_pro_analytics_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "تحلیل پیشرفته نسخه حرفه‌ای",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        ReportKeyValueRow(
                            label = "میانگین کارکرد در روزهای حضور",
                            value = PersianFormatters.formatDurationWords(avgDailyMinutes),
                            accent = StatusWork
                        )
                        ReportKeyValueRow(
                            label = "تراز خالص اضافه‌کار و کسری",
                            value = if (netOvertimeBalance >= 0) {
                                "+ ${PersianFormatters.formatDurationWords(netOvertimeBalance)}"
                            } else {
                                "- ${PersianFormatters.formatDurationWords(-netOvertimeBalance)}"
                            },
                            accent = if (netOvertimeBalance >= 0) StatusOvertime else StatusShortage
                        )
                    }
                }
            }
        }

        // Daily Details Header + Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "جزئیات ثبت‌های روزانه",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReportFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("report_filter_${filter.name}")
                        )
                    }
                }
            }
        }

        if (filteredRecords.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "در این ماه رکوردی مطابق فیلتر انتخاب‌شده وجود ندارد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(filteredRecords, key = { it.id }) { record ->
                AttendanceRecordCard(
                    record = record,
                    dateFormat = uiState.settings.dateFormat,
                    onEdit = { onEditRecord(record) },
                    onDeleteRequest = { pendingDelete = record }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun ReportKeyValueRow(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}
