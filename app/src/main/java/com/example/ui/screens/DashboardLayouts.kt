package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.jalali.DayHolidayStatus
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.DailyPrayerTimes
import com.example.domain.model.PrayerKey
import com.example.ui.DashboardUiState
import com.example.ui.components.accentColor
import com.example.ui.theme.LocalKarbanThemeSpec
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.StatusAbsence
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusOvertime
import com.example.ui.theme.StatusShortage
import com.example.ui.theme.StatusWork
import com.example.ui.theme.Turquoise400
import com.example.ui.theme.Turquoise500
import com.example.ui.theme.Turquoise600
import com.example.ui.theme.karbanCardBorder
import com.example.ui.theme.karbanCardElevation

internal data class DashboardKpiItem(
    val title: String,
    val value: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

internal fun buildDashboardKpis(uiState: DashboardUiState): List<DashboardKpiItem> {
    val summary = uiState.currentMonthSummary
    return listOf(
        DashboardKpiItem(
            title = "مجموع کارکرد ماه",
            value = PersianFormatters.formatDurationCompact(summary.totalWorkMinutes),
            subtitle = PersianFormatters.formatDurationWords(summary.totalWorkMinutes),
            icon = Icons.Outlined.Schedule,
            accent = StatusWork
        ),
        DashboardKpiItem(
            title = "اضافه‌کاری",
            value = PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes),
            subtitle = PersianFormatters.formatDurationWords(summary.totalOvertimeMinutes),
            icon = Icons.Outlined.TrendingUp,
            accent = StatusOvertime
        ),
        DashboardKpiItem(
            title = "کسری کار",
            value = PersianFormatters.formatDurationCompact(summary.totalShortageMinutes),
            subtitle = PersianFormatters.formatDurationWords(summary.totalShortageMinutes),
            icon = Icons.Outlined.HourglassBottom,
            accent = StatusShortage
        ),
        DashboardKpiItem(
            title = "روزهای غیبت",
            value = "${PersianFormatters.toPersianDigits(summary.totalAbsenceDays)} روز",
            subtitle = "${PersianFormatters.toPersianDigits(summary.authorizedAbsenceDays)} موجه • ${PersianFormatters.toPersianDigits(summary.unauthorizedAbsenceDays)} غیرموجه",
            icon = Icons.Outlined.EventBusy,
            accent = StatusAbsence
        ),
        DashboardKpiItem(
            title = "مانده مرخصی سالانه",
            value = "${PersianFormatters.formatDecimalDays(uiState.remainingAnnualLeaveDays)} روز",
            subtitle = "از سقف ${PersianFormatters.toPersianDigits(uiState.settings.annualLeaveQuotaDays)} روز",
            icon = Icons.Outlined.BeachAccess,
            accent = StatusLeave
        ),
        DashboardKpiItem(
            title = "حضور و ماموریت",
            value = "${PersianFormatters.toPersianDigits(summary.attendanceDays)} روز",
            subtitle = "ماموریت: ${PersianFormatters.toPersianDigits(summary.businessTripDays)} روز",
            icon = Icons.Outlined.EventAvailable,
            accent = Navy800
        )
    )
}

@Composable
internal fun ModernStudioTodayCard(
    uiState: DashboardUiState,
    todayHolidayInfo: DayHolidayStatus,
    hasTodayRecord: Boolean,
    onQuickAddAttendance: (JalaliDate) -> Unit,
    onQuickAddLeave: (JalaliDate) -> Unit,
    onOpenCalendar: () -> Unit
) {
    val spec = LocalKarbanThemeSpec.current
    Card(
        shape = RoundedCornerShape(spec.cardRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = karbanCardBorder(),
        elevation = karbanCardElevation(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = if (hasTodayRecord) {
                                StatusWork.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (hasTodayRecord) "تردد امروز ثبت شده" else "امروز در انتظار ثبت",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hasTodayRecord) StatusWork else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (uiState.settings.isDemoModeEnabled) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "آزمایشی",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = uiState.today.format(uiState.settings.dateFormat),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (todayHolidayInfo.occasions.isNotEmpty()) {
                        Text(
                            text = todayHolidayInfo.occasions.joinToString(" • ") { it.title },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (todayHolidayInfo.isOfficialHoliday) StatusAbsence
                            else MaterialTheme.colorScheme.secondary
                        )
                    } else {
                        val reqMins = uiState.settings.requiredMinutesForDay(
                            uiState.today,
                            isOfficialOrCustomHoliday = todayHolidayInfo.isHolidayOverall
                        )
                        Text(
                            text = if (reqMins > 0) {
                                "ساعت موظف امروز: ${PersianFormatters.formatDurationWords(reqMins)}"
                            } else {
                                "امروز روز غیرکاری است"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                TextButton(
                    onClick = onOpenCalendar,
                    modifier = Modifier.testTag("hero_open_calendar_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تقویم")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onQuickAddAttendance(uiState.today) },
                    shape = RoundedCornerShape(spec.buttonRadius),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_add_attendance_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ثبت حضور امروز", fontWeight = FontWeight.SemiBold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = { onQuickAddLeave(uiState.today) },
                    shape = RoundedCornerShape(spec.buttonRadius),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_add_leave_button")
                ) {
                    Text("مرخصی / غیبت", fontWeight = FontWeight.Medium, maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun ModernStudioBentoOverview(uiState: DashboardUiState) {
    val spec = LocalKarbanThemeSpec.current
    val summary = uiState.currentMonthSummary
    val monthTitle = "${JalaliDate.MONTH_NAMES[uiState.today.month - 1]} ${PersianFormatters.toPersianDigits(uiState.today.year)}"
    val targetWorkMinutes = (22 * uiState.settings.dailyRequiredMinutes).coerceAtLeast(1)
    val progress = (summary.totalWorkMinutes.toFloat() / targetWorkMinutes.toFloat()).coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "نمای کلی $monthTitle",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${PersianFormatters.toPersianDigits(summary.attendanceDays)} روز حضور",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Featured 2-card row: Monthly Work Progress + Leave Balance
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                shape = RoundedCornerShape(spec.cardRadius),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = karbanCardBorder(),
                elevation = karbanCardElevation(),
                modifier = Modifier.weight(1.35f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = StatusWork,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "کارکرد ماه",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = PersianFormatters.formatDurationCompact(summary.totalWorkMinutes),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = StatusWork,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round
                    )
                    Text(
                        text = PersianFormatters.formatDurationWords(summary.totalWorkMinutes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(spec.cardRadius),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ),
                border = karbanCardBorder(),
                elevation = karbanCardElevation(),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BeachAccess,
                            contentDescription = null,
                            tint = StatusLeave,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "مانده مرخصی",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${PersianFormatters.formatDecimalDays(uiState.remainingAnnualLeaveDays)} روز",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "سقف سالانه: ${PersianFormatters.toPersianDigits(uiState.settings.annualLeaveQuotaDays)} روز",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Secondary 2x2 priority grid
        val secondaryKpis = buildDashboardKpis(uiState).let { list ->
            listOf(list[1], list[2], list[3], list[5])
        }
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val columns = if (maxWidth >= 560.dp) 4 else 2
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                secondaryKpis.chunked(columns).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { item ->
                            DashboardKpiCard(item = item, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CompactPrayerStripCard(
    prayer: DailyPrayerTimes,
    onOpenPrayerTimes: () -> Unit
) {
    val spec = LocalKarbanThemeSpec.current
    Card(
        shape = RoundedCornerShape(spec.cardRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = karbanCardBorder(),
        elevation = karbanCardElevation(),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(spec.cardRadius))
            .clickable(onClick = onOpenPrayerTimes)
            .testTag("dashboard_prayer_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Mosque,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "اوقات شرعی ${prayer.cityName}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "صبح ${PersianFormatters.formatTimeOfDay(prayer.fajrMinutes)} • ظهر ${PersianFormatters.formatTimeOfDay(prayer.dhuhrMinutes)} • مغرب ${PersianFormatters.formatTimeOfDay(prayer.maghribMinutes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = "مشاهده",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
internal fun ClassicHeroCard(
    uiState: DashboardUiState,
    todayHolidayInfo: DayHolidayStatus,
    onQuickAddAttendance: (JalaliDate) -> Unit,
    onQuickAddLeave: (JalaliDate) -> Unit,
    onOpenCalendar: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(colors = listOf(Navy950, Navy900, Navy800, Turquoise600))
            )
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "کاربان",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "مدیریت شخصی حضور و ساعات کاری",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
                if (uiState.settings.isDemoModeEnabled) {
                    Surface(
                        color = Turquoise500.copy(alpha = 0.28f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "حالت آزمایشی",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Surface(
                color = Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = "تاریخ امروز",
                                tint = Turquoise400,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "امروز",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.75f)
                                )
                                Text(
                                    text = uiState.today.format(uiState.settings.dateFormat),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                        TextButton(
                            onClick = onOpenCalendar,
                            colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                            modifier = Modifier.testTag("hero_open_calendar_button")
                        ) {
                            Text("تقویم")
                        }
                    }
                    if (todayHolidayInfo.occasions.isNotEmpty()) {
                        Text(
                            text = todayHolidayInfo.occasions.joinToString(" • ") { it.title },
                            style = MaterialTheme.typography.labelSmall,
                            color = Turquoise400
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onQuickAddAttendance(uiState.today) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Turquoise500,
                        contentColor = Navy950
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_add_attendance_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ثبت حضور امروز", fontWeight = FontWeight.Bold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = { onQuickAddLeave(uiState.today) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_add_leave_button")
                ) {
                    Text("مرخصی / غیبت", fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun ClassicFullPrayerCard(
    prayer: DailyPrayerTimes,
    onOpenPrayerTimes: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenPrayerTimes)
            .testTag("dashboard_prayer_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Mosque,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "اوقات شرعی امروز — ${prayer.cityName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "روش: ${prayer.method.titleFa}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "تنظیمات",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PrayerKey.entries.forEach { key ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = key.titleFa.replace("اذان ", "").replace(" آفتاب", ""),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = PersianFormatters.formatTimeOfDay(prayer.minutesFor(key)),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun WarmPaperAgendaBanner(
    uiState: DashboardUiState,
    todayHolidayInfo: DayHolidayStatus,
    onQuickAddAttendance: (JalaliDate) -> Unit,
    onQuickAddLeave: (JalaliDate) -> Unit,
    onOpenCalendar: () -> Unit
) {
    val spec = LocalKarbanThemeSpec.current
    val summary = uiState.currentMonthSummary
    Card(
        shape = RoundedCornerShape(spec.cardRadius),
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
                        text = "دفتر روزانه کاربان",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = uiState.today.format(uiState.settings.dateFormat),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (todayHolidayInfo.occasions.isNotEmpty()) {
                        Text(
                            text = todayHolidayInfo.occasions.joinToString(" • ") { it.title },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpenCalendar,
                    shape = RoundedCornerShape(spec.buttonRadius),
                    modifier = Modifier.testTag("hero_open_calendar_button")
                ) {
                    Text("تقویم")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 3-column paper ledger strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("کارکرد ماه", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(PersianFormatters.formatDurationCompact(summary.totalWorkMinutes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StatusWork)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("اضافه‌کاری", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StatusOvertime)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("مانده مرخصی", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${PersianFormatters.formatDecimalDays(uiState.remainingAnnualLeaveDays)} روز", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StatusLeave)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onQuickAddAttendance(uiState.today) },
                    shape = RoundedCornerShape(spec.buttonRadius),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_add_attendance_button")
                ) {
                    Text("ثبت حضور امروز", fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onQuickAddLeave(uiState.today) },
                    shape = RoundedCornerShape(spec.buttonRadius),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_add_leave_button")
                ) {
                    Text("مرخصی / غیبت", maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun CompactFocusHeaderAndCarousel(
    uiState: DashboardUiState,
    onQuickAddAttendance: (JalaliDate) -> Unit,
    onQuickAddLeave: (JalaliDate) -> Unit,
    onOpenCalendar: () -> Unit
) {
    val spec = LocalKarbanThemeSpec.current
    val kpis = buildDashboardKpis(uiState)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            shape = RoundedCornerShape(spec.cardRadius),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = karbanCardBorder(),
            elevation = karbanCardElevation(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.today.format(uiState.settings.dateFormat),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${PersianFormatters.toPersianDigits(uiState.currentMonthSummary.attendanceDays)} روز حضور در این ماه",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { onQuickAddAttendance(uiState.today) },
                        shape = RoundedCornerShape(spec.buttonRadius),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("quick_add_attendance_button")
                    ) {
                        Text("ثبت حضور", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onQuickAddLeave(uiState.today) },
                        shape = RoundedCornerShape(spec.buttonRadius),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("quick_add_leave_button")
                    ) {
                        Text("مرخصی")
                    }
                    TextButton(
                        onClick = onOpenCalendar,
                        modifier = Modifier.testTag("hero_open_calendar_button")
                    ) {
                        Text("تقویم")
                    }
                }
            }
        }

        // Horizontal compact KPI strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            kpis.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(spec.cardRadius),
                    color = MaterialTheme.colorScheme.surface,
                    border = karbanCardBorder(),
                    modifier = Modifier.width(146.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(item.accent)
                            )
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = item.value,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CompactTimelineRecordRow(
    record: AttendanceRecord,
    dateFormat: com.example.domain.jalali.JalaliDateFormat,
    onEdit: () -> Unit
) {
    val spec = LocalKarbanThemeSpec.current
    val accent = record.recordType.accentColor()
    Surface(
        shape = RoundedCornerShape(spec.cardRadius),
        color = MaterialTheme.colorScheme.surface,
        border = karbanCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(spec.cardRadius))
            .clickable(onClick = onEdit)
            .testTag("record_card_${record.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${record.date.format(dateFormat)} • ${record.recordType.titleFa}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val detail = when (record.recordType) {
                    com.example.domain.model.RecordType.WORK ->
                        "کارکرد ${PersianFormatters.formatDurationCompact(record.netMinutes)}" +
                            if (record.overtimeMinutes > 0) " • اضافه ${PersianFormatters.formatDurationCompact(record.overtimeMinutes)}" else ""
                    com.example.domain.model.RecordType.HOURLY_LEAVE ->
                        "مدت مرخصی: ${PersianFormatters.formatDurationWords(record.leaveMinutes)}"
                    else -> record.notes.ifBlank { "ثبت روزانه" }
                }
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "ویرایش",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
internal fun DashboardKpiCard(
    item: DashboardKpiItem,
    modifier: Modifier = Modifier
) {
    val spec = LocalKarbanThemeSpec.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(spec.cardRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = karbanCardBorder(),
        elevation = karbanCardElevation()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(item.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = item.accent,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Text(
                text = item.value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun DashboardEmptyCard(
    today: JalaliDate,
    onQuickAddAttendance: (JalaliDate) -> Unit,
    onEnableDemoMode: () -> Unit
) {
    val spec = LocalKarbanThemeSpec.current
    Card(
        shape = RoundedCornerShape(spec.cardRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = karbanCardBorder(),
        elevation = karbanCardElevation(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircleOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = "هنوز ترددی ثبت نشده است",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "برای شروع می‌توانید حضور امروز را ثبت کنید یا برای بررسی امکانات، داده‌های آزمایشی را فعال نمایید.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Button(
                    onClick = { onQuickAddAttendance(today) },
                    shape = RoundedCornerShape(spec.buttonRadius),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("empty_add_first_button")
                ) {
                    Text("ثبت اولین تردد")
                }
                OutlinedButton(
                    onClick = onEnableDemoMode,
                    shape = RoundedCornerShape(spec.buttonRadius),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("enable_demo_mode_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Science,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("داده‌های آزمایشی")
                }
            }
        }
    }
}
