package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.RecordType
import com.example.ui.theme.LocalKarbanThemeSpec
import com.example.ui.theme.StatusAbsence
import com.example.ui.theme.StatusLeave
import com.example.ui.theme.StatusMission
import com.example.ui.theme.StatusOvertime
import com.example.ui.theme.StatusShortage
import com.example.ui.theme.StatusWork
import com.example.ui.theme.karbanCardBorder
import com.example.ui.theme.karbanCardElevation

fun RecordType.accentColor(): Color = when (this) {
    RecordType.WORK -> StatusWork
    RecordType.ANNUAL_LEAVE, RecordType.MEDICAL_LEAVE, RecordType.HOURLY_LEAVE -> StatusLeave
    RecordType.AUTHORIZED_ABSENCE, RecordType.UNAUTHORIZED_ABSENCE -> StatusAbsence
    RecordType.BUSINESS_TRIP -> StatusMission
}

fun RecordType.icon(): ImageVector = when (this) {
    RecordType.WORK -> Icons.Outlined.WorkOutline
    RecordType.ANNUAL_LEAVE -> Icons.Outlined.BeachAccess
    RecordType.MEDICAL_LEAVE -> Icons.Outlined.LocalHospital
    RecordType.HOURLY_LEAVE -> Icons.Outlined.AccessTime
    RecordType.AUTHORIZED_ABSENCE, RecordType.UNAUTHORIZED_ABSENCE -> Icons.Outlined.EventBusy
    RecordType.BUSINESS_TRIP -> Icons.Outlined.FlightTakeoff
}

@Composable
fun RecordTypeBadge(
    recordType: RecordType,
    modifier: Modifier = Modifier
) {
    val color = recordType.accentColor()
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = recordType.icon(),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = recordType.titleFa,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun AttendanceRecordCard(
    record: AttendanceRecord,
    dateFormat: JalaliDateFormat,
    onEdit: () -> Unit,
    onDeleteRequest: () -> Unit,
    modifier: Modifier = Modifier,
    showDateHeader: Boolean = true
) {
    val accent = record.recordType.accentColor()
    val spec = LocalKarbanThemeSpec.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("record_card_${record.id}"),
        shape = RoundedCornerShape(spec.cardRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = karbanCardBorder(),
        elevation = karbanCardElevation()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RecordTypeBadge(recordType = record.recordType)
                    if (record.isDemoData) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "آزمایشی",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (showDateHeader) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = record.date.format(dateFormat),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                when (record.recordType) {
                    RecordType.WORK -> {
                        val arr = record.arrivalMinutes?.let { PersianFormatters.formatTimeOfDay(it) } ?: "--:--"
                        val dep = record.departureMinutes?.let { PersianFormatters.formatTimeOfDay(it) } ?: "--:--"
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "ورود $arr  •  خروج $dep",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (record.isOvernight) {
                                Icon(
                                    imageVector = Icons.Outlined.NightsStay,
                                    contentDescription = "شیفت شبانه",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MiniMetricChip(
                                label = "کارکرد ${PersianFormatters.formatDurationCompact(record.netMinutes)}",
                                color = StatusWork
                            )
                            if (record.overtimeMinutes > 0) {
                                MiniMetricChip(
                                    label = "اضافه ${PersianFormatters.formatDurationCompact(record.overtimeMinutes)}",
                                    color = StatusOvertime
                                )
                            }
                            if (record.shortageMinutes > 0) {
                                MiniMetricChip(
                                    label = "کسری ${PersianFormatters.formatDurationCompact(record.shortageMinutes)}",
                                    color = StatusShortage
                                )
                            }
                        }
                        if (record.breakMinutes > 0 || record.isManualOverride) {
                            Spacer(modifier = Modifier.height(4.dp))
                            val extras = buildList {
                                if (record.breakMinutes > 0) {
                                    add("استراحت: ${PersianFormatters.toPersianDigits(record.breakMinutes)} دقیقه")
                                }
                                if (record.isManualOverride) {
                                    add("اصلاح دستی")
                                }
                            }.joinToString("  •  ")
                            Text(
                                text = extras,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    RecordType.HOURLY_LEAVE -> {
                        Text(
                            text = "مدت مرخصی ساعتی: ${PersianFormatters.formatDurationWords(record.leaveMinutes)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    else -> {
                        Text(
                            text = "ثبت روزانه بدون احتساب در ساعات کارکرد واقعی",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (record.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = record.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_record_${record.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "ویرایش رکورد",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDeleteRequest,
                    modifier = Modifier.testTag("delete_record_${record.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "حذف رکورد",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun MiniMetricChip(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmText: String = "تایید و حذف",
    dismissText: String = "انصراف",
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                ),
                modifier = Modifier.testTag("confirm_dialog_button")
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_dialog_button")
            ) {
                Text(dismissText)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersianTimePickerDialog(
    title: String,
    initialMinutes: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val safeMinutes = ((initialMinutes % 1440) + 1440) % 1440
    val state = rememberTimePickerState(
        initialHour = safeMinutes / 60,
        initialMinute = safeMinutes % 60,
        is24Hour = true
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                // TimePicker dial/digits are easiest to read in LTR orientation internally
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    TimePicker(state = state)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("انصراف")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(state.hour * 60 + state.minute) },
                        modifier = Modifier.testTag("time_picker_confirm")
                    ) {
                        Text("تایید")
                    }
                }
            }
        }
    }
}

@Composable
fun JalaliDatePickerDialog(
    initialDate: JalaliDate,
    onConfirm: (JalaliDate) -> Unit,
    onDismiss: () -> Unit
) {
    var displayYear by remember { mutableIntStateOf(initialDate.year) }
    var displayMonth by remember { mutableIntStateOf(initialDate.month) }
    var selectedDay by remember { mutableIntStateOf(initialDate.day) }

    val daysCount = JalaliDate.daysInMonth(displayYear, displayMonth)
    val clampedDay = selectedDay.coerceAtMost(daysCount)
    val firstDayOfWeek = JalaliDate(displayYear, displayMonth, 1).persianDayOfWeek()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Text(
                    text = "انتخاب تاریخ شمسی",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Month/Year navigation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val prev = JalaliDate(displayYear, displayMonth, 1).plusMonths(-1)
                            displayYear = prev.year
                            displayMonth = prev.month
                            selectedDay = selectedDay.coerceAtMost(JalaliDate.daysInMonth(displayYear, displayMonth))
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "ماه قبل"
                        )
                    }
                    Text(
                        text = "${JalaliDate.MONTH_NAMES[displayMonth - 1]} ${PersianFormatters.toPersianDigits(displayYear)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = {
                            val next = JalaliDate(displayYear, displayMonth, 1).plusMonths(1)
                            displayYear = next.year
                            displayMonth = next.month
                            selectedDay = selectedDay.coerceAtMost(JalaliDate.daysInMonth(displayYear, displayMonth))
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "ماه بعد"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Weekday headers
                Row(modifier = Modifier.fillMaxWidth()) {
                    JalaliDate.WEEKDAY_SHORT_NAMES.forEach { shortName ->
                        Text(
                            text = shortName,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))

                val totalCells = firstDayOfWeek + daysCount
                val rows = (totalCells + 6) / 7
                for (row in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val dayNum = cellIndex - firstDayOfWeek + 1
                            if (dayNum in 1..daysCount) {
                                val isSelected = dayNum == clampedDay
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.secondary
                                            else Color.Transparent
                                        )
                                        .clickable { selectedDay = dayNum },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = PersianFormatters.toPersianDigits(dayNum),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSecondary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            val today = JalaliDate.today()
                            displayYear = today.year
                            displayMonth = today.month
                            selectedDay = today.day
                        }
                    ) {
                        Text("امروز")
                    }
                    Row {
                        TextButton(onClick = onDismiss) {
                            Text("انصراف")
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = {
                                onConfirm(JalaliDate(displayYear, displayMonth, clampedDay))
                            },
                            modifier = Modifier.testTag("date_picker_confirm")
                        ) {
                            Text("تایید")
                        }
                    }
                }
            }
        }
    }
}
