package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.calculation.WorkCalculator
import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CustomHoliday
import com.example.domain.model.RecordType
import com.example.domain.model.WorkSettings
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.PersianTimePickerDialog
import com.example.ui.components.accentColor
import com.example.ui.components.icon
import com.example.ui.theme.StatusOvertime
import com.example.ui.theme.StatusShortage
import com.example.ui.theme.StatusWork

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecordEditorScreen(
    existingRecord: AttendanceRecord?,
    initialDate: JalaliDate,
    initialIsLeaveMode: Boolean,
    settings: WorkSettings,
    customHolidays: Map<String, CustomHoliday>,
    onSave: (AttendanceRecord) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit
) {
    var selectedDate by remember(existingRecord, initialDate) {
        mutableStateOf(existingRecord?.date ?: initialDate)
    }
    var selectedType by remember(existingRecord, initialIsLeaveMode) {
        mutableStateOf(
            existingRecord?.recordType ?: if (initialIsLeaveMode) RecordType.ANNUAL_LEAVE else RecordType.WORK
        )
    }
    var arrivalMinutes by remember(existingRecord) {
        mutableIntStateOf(existingRecord?.arrivalMinutes ?: (8 * 60))
    }
    var departureMinutes by remember(existingRecord) {
        mutableIntStateOf(existingRecord?.departureMinutes ?: (16 * 60 + 30))
    }
    var breakMinutesText by remember(existingRecord) {
        mutableStateOf((existingRecord?.breakMinutes ?: 30).toString())
    }
    var isOvernight by remember(existingRecord) {
        mutableStateOf(existingRecord?.isOvernight ?: false)
    }
    var leaveHoursText by remember(existingRecord) {
        val mins = existingRecord?.leaveMinutes ?: 120
        mutableStateOf((mins / 60).toString())
    }
    var leaveMinsText by remember(existingRecord) {
        val mins = existingRecord?.leaveMinutes ?: 120
        mutableStateOf((mins % 60).toString())
    }
    var isManualOverride by remember(existingRecord) {
        mutableStateOf(existingRecord?.isManualOverride ?: false)
    }
    var manualNetText by remember(existingRecord) {
        mutableStateOf((existingRecord?.netMinutes ?: 480).toString())
    }
    var manualOvertimeText by remember(existingRecord) {
        mutableStateOf((existingRecord?.overtimeMinutes ?: 0).toString())
    }
    var manualShortageText by remember(existingRecord) {
        mutableStateOf((existingRecord?.shortageMinutes ?: 0).toString())
    }
    var notes by remember(existingRecord) {
        mutableStateOf(existingRecord?.notes ?: "")
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showArrivalPicker by remember { mutableStateOf(false) }
    var showDeparturePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val holidayStatus = remember(selectedDate, customHolidays) {
        com.example.domain.jalali.IranianHolidaysCatalog.evaluateDay(
            selectedDate,
            customHolidays[selectedDate.key]?.title
        )
    }
    val isCustomHoliday = holidayStatus.isHolidayOverall
    val breakMinutes = PersianFormatters.toLatinDigits(breakMinutesText).toIntOrNull() ?: -1

    val calc = remember(
        selectedDate,
        arrivalMinutes,
        departureMinutes,
        breakMinutes,
        isOvernight,
        isCustomHoliday,
        settings
    ) {
        WorkCalculator.calculateWorkMetrics(
            date = selectedDate,
            arrivalMinutes = arrivalMinutes,
            departureMinutes = departureMinutes,
            breakMinutes = breakMinutes,
            isOvernight = isOvernight,
            isCustomHoliday = isCustomHoliday,
            settings = settings
        )
    }

    // Sync manual fields from auto calculation when manual override is turned off
    LaunchedEffect(calc.netMinutes, calc.overtimeMinutes, calc.shortageMinutes, isManualOverride) {
        if (!isManualOverride && calc.isValid) {
            manualNetText = calc.netMinutes.toString()
            manualOvertimeText = calc.overtimeMinutes.toString()
            manualShortageText = calc.shortageMinutes.toString()
        }
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialDate = selectedDate,
            onConfirm = {
                selectedDate = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
    if (showArrivalPicker) {
        PersianTimePickerDialog(
            title = "ساعت ورود",
            initialMinutes = arrivalMinutes,
            onConfirm = {
                arrivalMinutes = it
                showArrivalPicker = false
            },
            onDismiss = { showArrivalPicker = false }
        )
    }
    if (showDeparturePicker) {
        PersianTimePickerDialog(
            title = "ساعت خروج",
            initialMinutes = departureMinutes,
            onConfirm = {
                departureMinutes = it
                showDeparturePicker = false
            },
            onDismiss = { showDeparturePicker = false }
        )
    }
    if (showDeleteConfirm && existingRecord != null) {
        ConfirmActionDialog(
            title = "حذف رکورد",
            message = "آیا از حذف این رکورد مطمئن هستید؟",
            onConfirm = {
                showDeleteConfirm = false
                onDelete(existingRecord.id)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    val isWorkTab = selectedType == RecordType.WORK
    val hourlyLeaveTotalMins = ((PersianFormatters.toLatinDigits(leaveHoursText).toIntOrNull() ?: 0) * 60) +
        (PersianFormatters.toLatinDigits(leaveMinsText).toIntOrNull() ?: 0)

    val canSave = when (selectedType) {
        RecordType.WORK -> {
            if (isManualOverride) {
                val n = PersianFormatters.toLatinDigits(manualNetText).toIntOrNull()
                val o = PersianFormatters.toLatinDigits(manualOvertimeText).toIntOrNull()
                val s = PersianFormatters.toLatinDigits(manualShortageText).toIntOrNull()
                n != null && o != null && s != null && n >= 0 && o >= 0 && s >= 0 && breakMinutes >= 0
            } else {
                calc.isValid
            }
        }
        RecordType.HOURLY_LEAVE -> hourlyLeaveTotalMins in 1..1440
        else -> true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (existingRecord == null) "ثبت جدید" else "ویرایش رکورد",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("editor_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت"
                        )
                    }
                },
                actions = {
                    if (existingRecord != null) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("editor_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "حذف رکورد",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("record_editor_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Shamsi Date Picker Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showDatePicker = true }
                        .testTag("editor_date_selector")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Column {
                                Text(
                                    text = "تاریخ شمسی",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = selectedDate.format(settings.dateFormat),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = "تغییر تاریخ",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Mode Switcher: Work vs Leave/Absence/Mission
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = isWorkTab,
                        onClick = { selectedType = RecordType.WORK },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("tab_work_entry")
                    ) {
                        Text("حضور کاری")
                    }
                    SegmentedButton(
                        selected = !isWorkTab,
                        onClick = {
                            if (selectedType == RecordType.WORK) {
                                selectedType = RecordType.ANNUAL_LEAVE
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("tab_leave_absence")
                    ) {
                        Text("مرخصی / غیبت / ماموریت")
                    }
                }
            }

            if (isWorkTab) {
                // Arrival / Departure Time Pickers
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TimeSelectorBox(
                                    label = "ساعت ورود",
                                    minutes = arrivalMinutes,
                                    onClick = { showArrivalPicker = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("arrival_time_button")
                                )
                                TimeSelectorBox(
                                    label = "ساعت خروج",
                                    minutes = departureMinutes,
                                    onClick = { showDeparturePicker = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("departure_time_button")
                                )
                            }

                            // Overnight shift switch
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.NightsStay,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Column {
                                        Text(
                                            text = "شیفت شبانه (عبور از نیمه‌شب)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "ساعت خروج مربوط به بامداد روز بعد است",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = isOvernight,
                                    onCheckedChange = { isOvernight = it },
                                    modifier = Modifier.testTag("overnight_switch")
                                )
                            }

                            // Break Duration
                            Text(
                                text = "مدت استراحت (دقیقه)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0, 15, 30, 45, 60).forEach { preset ->
                                    FilterChip(
                                        selected = breakMinutes == preset,
                                        onClick = { breakMinutesText = preset.toString() },
                                        label = { Text("${PersianFormatters.toPersianDigits(preset)} دق") }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = breakMinutesText,
                                onValueChange = { breakMinutesText = it.take(3) },
                                label = { Text("مدت استراحت به دقیقه") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("break_minutes_input")
                            )
                        }
                    }
                }

                // Live Calculation Preview Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (calc.isValid) MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!calc.isValid) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = calc.errorMessage ?: "مقادیر نامعتبر",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            } else {
                                Text(
                                    text = "محاسبه خودکار ساعات کاری",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    CalcStatColumn(
                                        label = "موظف روز",
                                        value = PersianFormatters.formatDurationCompact(calc.requiredMinutes),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    CalcStatColumn(
                                        label = "کارکرد خالص",
                                        value = PersianFormatters.formatDurationCompact(calc.netMinutes),
                                        color = StatusWork
                                    )
                                    CalcStatColumn(
                                        label = "اضافه‌کاری",
                                        value = PersianFormatters.formatDurationCompact(calc.overtimeMinutes),
                                        color = StatusOvertime
                                    )
                                    CalcStatColumn(
                                        label = "کسری کار",
                                        value = PersianFormatters.formatDurationCompact(calc.shortageMinutes),
                                        color = StatusShortage
                                    )
                                }
                            }

                            // Manual correction option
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
                                        imageVector = Icons.Outlined.EditNote,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "اصلاح دستی مقادیر (به دقیقه)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Switch(
                                    checked = isManualOverride,
                                    onCheckedChange = { isManualOverride = it },
                                    modifier = Modifier.testTag("manual_override_switch")
                                )
                            }

                            if (isManualOverride) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = manualNetText,
                                        onValueChange = { manualNetText = it.take(4) },
                                        label = { Text("کارکرد (دق)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = manualOvertimeText,
                                        onValueChange = { manualOvertimeText = it.take(4) },
                                        label = { Text("اضافه (دق)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = manualShortageText,
                                        onValueChange = { manualShortageText = it.take(4) },
                                        label = { Text("کسری (دق)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Leave, Absence & Business Trip Selector
                item {
                    val types = listOf(
                        RecordType.ANNUAL_LEAVE,
                        RecordType.MEDICAL_LEAVE,
                        RecordType.HOURLY_LEAVE,
                        RecordType.AUTHORIZED_ABSENCE,
                        RecordType.UNAUTHORIZED_ABSENCE,
                        RecordType.BUSINESS_TRIP
                    )
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "انتخاب نوع مرخصی، غیبت یا ماموریت",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                types.forEach { type ->
                                    FilterChip(
                                        selected = selectedType == type,
                                        onClick = { selectedType = type },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = type.icon(),
                                                contentDescription = null,
                                                tint = type.accentColor(),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text(type.titleFa) },
                                        modifier = Modifier.testTag("type_chip_${type.name}")
                                    )
                                }
                            }

                            if (selectedType == RecordType.HOURLY_LEAVE) {
                                Text(
                                    text = "مدت مرخصی ساعتی",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = leaveHoursText,
                                        onValueChange = { leaveHoursText = it.take(2) },
                                        label = { Text("ساعت") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("hourly_leave_hours")
                                    )
                                    OutlinedTextField(
                                        value = leaveMinsText,
                                        onValueChange = { leaveMinsText = it.take(2) },
                                        label = { Text("دقیقه") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("hourly_leave_minutes")
                                    )
                                }
                                if (hourlyLeaveTotalMins <= 0) {
                                    Text(
                                        text = "مدت مرخصی ساعتی باید بیشتر از ۰ دقیقه باشد.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }

                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "یادآوری: مرخصی‌ها، غیبت‌ها و ماموریت‌ها به صورت مجزا گزارش‌گیری می‌شوند و در جمع ساعات کارکرد واقعی محاسبه نمی‌گردند.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Daily Notes
            item {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("یادداشت روزانه (اختیاری)") },
                    placeholder = { Text("توضیحات تکمیلی درباره کارکرد، مرخصی یا ماموریت...") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_notes_input")
                )
            }

            // Save & Delete Actions
            item {
                Button(
                    onClick = {
                        val finalRecord = if (selectedType == RecordType.WORK) {
                            val finalNet = if (isManualOverride) {
                                PersianFormatters.toLatinDigits(manualNetText).toIntOrNull() ?: calc.netMinutes
                            } else calc.netMinutes
                            val finalOt = if (isManualOverride) {
                                PersianFormatters.toLatinDigits(manualOvertimeText).toIntOrNull() ?: calc.overtimeMinutes
                            } else calc.overtimeMinutes
                            val finalSh = if (isManualOverride) {
                                PersianFormatters.toLatinDigits(manualShortageText).toIntOrNull() ?: calc.shortageMinutes
                            } else calc.shortageMinutes

                            AttendanceRecord(
                                id = existingRecord?.id ?: 0L,
                                date = selectedDate,
                                recordType = RecordType.WORK,
                                arrivalMinutes = arrivalMinutes,
                                departureMinutes = departureMinutes,
                                breakMinutes = breakMinutes.coerceAtLeast(0),
                                isOvernight = isOvernight,
                                leaveMinutes = 0,
                                netMinutes = finalNet.coerceAtLeast(0),
                                overtimeMinutes = finalOt.coerceAtLeast(0),
                                shortageMinutes = finalSh.coerceAtLeast(0),
                                isManualOverride = isManualOverride,
                                notes = notes.trim(),
                                isDemoData = existingRecord?.isDemoData ?: false,
                                createdAt = existingRecord?.createdAt ?: System.currentTimeMillis()
                            )
                        } else {
                            AttendanceRecord(
                                id = existingRecord?.id ?: 0L,
                                date = selectedDate,
                                recordType = selectedType,
                                arrivalMinutes = null,
                                departureMinutes = null,
                                breakMinutes = 0,
                                isOvernight = false,
                                leaveMinutes = if (selectedType == RecordType.HOURLY_LEAVE) hourlyLeaveTotalMins else 0,
                                netMinutes = 0,
                                overtimeMinutes = 0,
                                shortageMinutes = 0,
                                isManualOverride = false,
                                notes = notes.trim(),
                                isDemoData = existingRecord?.isDemoData ?: false,
                                createdAt = existingRecord?.createdAt ?: System.currentTimeMillis()
                            )
                        }
                        onSave(finalRecord)
                    },
                    enabled = canSave,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_record_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Save,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (existingRecord == null) "ذخیره رکورد" else "ثبت تغییرات",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (existingRecord != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("delete_record_bottom_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حذف این رکورد")
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }
}

@Composable
private fun TimeSelectorBox(
    label: String,
    minutes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = PersianFormatters.formatTimeOfDay(minutes),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Icon(
                imageVector = Icons.Outlined.AccessTime,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun CalcStatColumn(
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
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
