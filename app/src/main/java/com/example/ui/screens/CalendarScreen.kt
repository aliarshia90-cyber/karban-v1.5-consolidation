package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.jalali.DayHolidayStatus
import com.example.domain.jalali.IranianHolidaysCatalog
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.RecordType
import com.example.ui.CalendarUiState
import com.example.ui.components.AttendanceRecordCard
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.accentColor
import com.example.ui.theme.LocalKarbanThemeSpec
import com.example.ui.theme.StatusAbsence
import com.example.ui.theme.StatusHoliday
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusMission
import com.example.ui.theme.StatusShortage
import com.example.ui.theme.StatusWork
import com.example.ui.theme.karbanCardBorder
import com.example.ui.theme.karbanCardElevation

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
    uiState: CalendarUiState,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onGoToday: () -> Unit,
    onSelectDate: (JalaliDate) -> Unit,
    onToggleCustomHoliday: (JalaliDate) -> Unit,
    onAddAttendanceForDate: (JalaliDate) -> Unit,
    onAddLeaveForDate: (JalaliDate) -> Unit,
    onEditRecord: (AttendanceRecord) -> Unit,
    onDeleteRecord: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<AttendanceRecord?>(null) }

    pendingDelete?.let { target ->
        ConfirmActionDialog(
            title = "حذف رکورد",
            message = "آیا از حذف این مورد در تاریخ ${target.date.format(uiState.settings.dateFormat)} مطمئن هستید؟",
            onConfirm = {
                onDeleteRecord(target.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }

    val recordsByDate = remember(uiState.monthRecords) {
        uiState.monthRecords.groupBy { it.date.key }
    }
    val daysCount = JalaliDate.daysInMonth(uiState.year, uiState.month)
    val firstDayOfWeek = JalaliDate(uiState.year, uiState.month, 1).persianDayOfWeek()

    val monthHolidaysMap = remember(uiState.year, uiState.month, uiState.customHolidays) {
        (1..daysCount).associate { dayNum ->
            val d = JalaliDate(uiState.year, uiState.month, dayNum)
            val customTitle = uiState.customHolidays[d.key]?.title
            dayNum to IranianHolidaysCatalog.evaluateDay(d, customTitle)
        }
    }

    val selectedDayRecords = recordsByDate[uiState.selectedDate.key].orEmpty()
    val selectedCustomHoliday = uiState.customHolidays[uiState.selectedDate.key]
    val selectedHolidayStatus = remember(uiState.selectedDate, selectedCustomHoliday) {
        IranianHolidaysCatalog.evaluateDay(uiState.selectedDate, selectedCustomHoliday?.title)
    }
    val isSelectedNonWorking = uiState.settings.isNonWorkingDay(
        uiState.selectedDate,
        isOfficialOrCustomHoliday = selectedHolidayStatus.isHolidayOverall
    )

    val themeSpec = LocalKarbanThemeSpec.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("calendar_screen"),
        contentPadding = PaddingValues(themeSpec.contentPadding),
        verticalArrangement = Arrangement.spacedBy(themeSpec.sectionSpacing)
    ) {
        // Month Switcher Card
        item {
            Card(
                shape = RoundedCornerShape(themeSpec.cardRadius),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = karbanCardBorder(),
                elevation = karbanCardElevation()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onPrevMonth,
                            modifier = Modifier.testTag("calendar_prev_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "ماه قبل"
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${JalaliDate.MONTH_NAMES[uiState.month - 1]} ${PersianFormatters.toPersianDigits(uiState.year)}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = onGoToday,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.testTag("calendar_today_button")
                            ) {
                                Text(
                                    text = "بازگشت به امروز",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        IconButton(
                            onClick = onNextMonth,
                            modifier = Modifier.testTag("calendar_next_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "ماه بعد"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Weekday header
                    Row(modifier = Modifier.fillMaxWidth()) {
                        JalaliDate.WEEKDAY_SHORT_NAMES.forEachIndexed { idx, label ->
                            val isWeekendHeader = idx == 6 || uiState.settings.weekendDays.contains(idx)
                            Text(
                                text = label,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isWeekendHeader) StatusHoliday
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Jalali grid
                    val totalCells = firstDayOfWeek + daysCount
                    val rows = (totalCells + 6) / 7
                    for (row in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (col in 0 until 7) {
                                val cellIndex = row * 7 + col
                                val dayNum = cellIndex - firstDayOfWeek + 1
                                if (dayNum in 1..daysCount) {
                                    val date = JalaliDate(uiState.year, uiState.month, dayNum)
                                    val dayRecords = recordsByDate[date.key].orEmpty()
                                    val holidayStatus = monthHolidaysMap[dayNum]
                                        ?: IranianHolidaysCatalog.evaluateDay(date, null)
                                    val isConfiguredNonWorking = uiState.settings.isNonWorkingDay(
                                        date,
                                        isOfficialOrCustomHoliday = holidayStatus.isHolidayOverall
                                    )
                                    val isSelected = date == uiState.selectedDate
                                    val isToday = date == uiState.today

                                    CalendarDayCell(
                                        dayNum = dayNum,
                                        dayRecords = dayRecords,
                                        holidayStatus = holidayStatus,
                                        isConfiguredNonWorking = isConfiguredNonWorking,
                                        isSelected = isSelected,
                                        isToday = isToday,
                                        onClick = { onSelectDate(date) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("calendar_day_$dayNum")
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Legend Row
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LegendDot("حضور", StatusWork)
                        LegendDot("مرخصی", StatusLeave)
                        LegendDot("غیبت", StatusAbsence)
                        LegendDot("ماموریت", StatusMission)
                        LegendDot("جمعه / تعطیل رسمی", StatusHoliday)
                        LegendDot("مناسبت", StatusShortage)
                    }
                }
            }
        }

        // Selected Date Panel with Holiday/Occasion Details
        item {
            Card(
                shape = RoundedCornerShape(themeSpec.cardRadius),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = karbanCardBorder(),
                elevation = karbanCardElevation(),
                modifier = Modifier.fillMaxWidth()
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.selectedDate.format(uiState.settings.dateFormat),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            val reqMins = uiState.settings.requiredMinutesForDay(
                                uiState.selectedDate,
                                isOfficialOrCustomHoliday = selectedHolidayStatus.isHolidayOverall
                            )
                            val statusText = when {
                                selectedHolidayStatus.isOfficialHoliday -> "تعطیل رسمی تقویم ایران"
                                selectedCustomHoliday != null -> "تعطیل ثبت‌شده (${selectedCustomHoliday.title})"
                                selectedHolidayStatus.isFriday -> "جمعه (تعطیل پایان هفته)"
                                isSelectedNonWorking -> "روز تعطیل پایان هفته"
                                else -> "روز کاری عادی • ساعت موظف: ${PersianFormatters.formatDurationWords(reqMins)}"
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelectedNonWorking || selectedHolidayStatus.isFriday) StatusHoliday
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedButton(
                            onClick = { onToggleCustomHoliday(uiState.selectedDate) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("toggle_holiday_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Celebration,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (selectedCustomHoliday != null) "لغو تعطیلی" else "ثبت تعطیلی",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    // Show all official/national/religious occasions for the selected date
                    if (selectedHolidayStatus.occasions.isNotEmpty()) {
                        Surface(
                            color = if (selectedHolidayStatus.isOfficialHoliday) {
                                StatusHoliday.copy(alpha = 0.09f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("selected_date_occasions")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.EventNote,
                                        contentDescription = null,
                                        tint = if (selectedHolidayStatus.isOfficialHoliday) StatusHoliday else StatusShortage,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "مناسبت‌های این روز",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                selectedHolidayStatus.occasions.forEach { occ ->
                                    Column {
                                        Text(
                                            text = "• ${occ.title}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (occ.isPublicHoliday) StatusHoliday else MaterialTheme.colorScheme.onSurface
                                        )
                                        val note = buildString {
                                            append(occ.category.labelFa)
                                            if (occ.isLunarCalendarDerived) {
                                                append(" — تطبیق تقویم قمری")
                                            }
                                        }
                                        Text(
                                            text = note,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onAddAttendanceForDate(uiState.selectedDate) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("calendar_add_work_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ثبت حضور")
                        }
                        OutlinedButton(
                            onClick = { onAddLeaveForDate(uiState.selectedDate) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("calendar_add_leave_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("مرخصی / غیبت")
                        }
                    }
                }
            }
        }

        if (selectedDayRecords.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "برای این تاریخ رکوردی ثبت نشده است.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(selectedDayRecords, key = { it.id }) { record ->
                AttendanceRecordCard(
                    record = record,
                    dateFormat = uiState.settings.dateFormat,
                    showDateHeader = false,
                    onEdit = { onEditRecord(record) },
                    onDeleteRequest = { pendingDelete = record }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun CalendarDayCell(
    dayNum: Int,
    dayRecords: List<AttendanceRecord>,
    holidayStatus: DayHolidayStatus,
    isConfiguredNonWorking: Boolean,
    isSelected: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isHolidayVisual = holidayStatus.isFriday || holidayStatus.isHolidayOverall || isConfiguredNonWorking
    val hasOccasionOnly = !isHolidayVisual && holidayStatus.occasions.isNotEmpty()

    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        dayRecords.any { it.recordType == RecordType.WORK } -> StatusWork.copy(alpha = 0.14f)
        dayRecords.any { it.recordType.countsAsAbsenceDay } -> StatusAbsence.copy(alpha = 0.14f)
        dayRecords.any { it.recordType.isLeaveType } -> StatusLeave.copy(alpha = 0.14f)
        dayRecords.any { it.recordType == RecordType.BUSINESS_TRIP } -> StatusMission.copy(alpha = 0.14f)
        holidayStatus.isOfficialHoliday || holidayStatus.isCustomHoliday -> StatusHoliday.copy(alpha = 0.15f)
        holidayStatus.isFriday || isConfiguredNonWorking -> StatusHoliday.copy(alpha = 0.08f)
        hasOccasionOnly -> StatusShortage.copy(alpha = 0.09f)
        else -> Color.Transparent
    }

    val textColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        isHolidayVisual -> StatusHoliday
        else -> MaterialTheme.colorScheme.onSurface
    }

    val borderModifier = when {
        isToday && !isSelected -> Modifier.border(
            1.6.dp,
            MaterialTheme.colorScheme.secondary,
            RoundedCornerShape(12.dp)
        )
        (holidayStatus.isOfficialHoliday || holidayStatus.isCustomHoliday) && !isSelected -> Modifier.border(
            1.dp,
            StatusHoliday.copy(alpha = 0.4f),
            RoundedCornerShape(12.dp)
        )
        else -> Modifier
    }

    Box(
        modifier = modifier
            .aspectRatio(0.95f)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .then(borderModifier)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = PersianFormatters.toPersianDigits(dayNum),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected || isToday || holidayStatus.isOfficialHoliday) FontWeight.Bold else FontWeight.Medium,
                color = textColor
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                dayRecords.distinctBy { it.recordType }.take(2).forEach { rec ->
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) Color.White else rec.recordType.accentColor())
                    )
                }
                if (holidayStatus.occasions.isNotEmpty() && dayRecords.size < 3) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) Color.White
                                else if (holidayStatus.isOfficialHoliday) StatusHoliday
                                else StatusShortage
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
