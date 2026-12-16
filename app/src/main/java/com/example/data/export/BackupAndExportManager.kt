package com.example.data.export

import com.example.domain.jalali.JalaliDate
import com.example.domain.jalali.JalaliDateFormat
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AttendanceRecord
import com.example.domain.model.CustomHoliday
import com.example.domain.model.MonthlyReportSummary
import com.example.domain.model.OvertimeRule
import com.example.domain.model.RecordType
import com.example.domain.model.WorkSettings
import org.json.JSONArray
import org.json.JSONObject

data class KarbanBackupPayload(
    val records: List<AttendanceRecord>,
    val holidays: List<CustomHoliday>,
    val settings: WorkSettings?
)

object BackupAndExportManager {

    fun exportToJson(
        records: List<AttendanceRecord>,
        holidays: List<CustomHoliday>,
        settings: WorkSettings
    ): String {
        val root = JSONObject()
        root.put("app", "Karban")
        root.put("schemaVersion", 1)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val settingsObj = JSONObject().apply {
            put("dailyRequiredMinutes", settings.dailyRequiredMinutes)
            put("workingDays", JSONArray(settings.workingDays.sorted()))
            put("weekendDays", JSONArray(settings.weekendDays.sorted()))
            put("useCustomSchedule", settings.useCustomSchedule)
            put("customScheduleMinutes", JSONObject().apply {
                settings.customScheduleMinutes.forEach { (k, v) -> put(k.toString(), v) }
            })
            put("overtimeRule", settings.overtimeRule.name)
            put("overtimeThresholdMinutes", settings.overtimeThresholdMinutes)
            put("countHolidayWorkAsOvertime", settings.countHolidayWorkAsOvertime)
            put("annualLeaveQuotaDays", settings.annualLeaveQuotaDays)
            put("dateFormat", settings.dateFormat.name)
        }
        root.put("settings", settingsObj)

        val recordsArr = JSONArray()
        records.forEach { r ->
            recordsArr.put(
                JSONObject().apply {
                    put("jalaliYear", r.date.year)
                    put("jalaliMonth", r.date.month)
                    put("jalaliDay", r.date.day)
                    put("recordType", r.recordType.name)
                    if (r.arrivalMinutes != null) put("arrivalMinutes", r.arrivalMinutes)
                    if (r.departureMinutes != null) put("departureMinutes", r.departureMinutes)
                    put("breakMinutes", r.breakMinutes)
                    put("isOvernight", r.isOvernight)
                    put("leaveMinutes", r.leaveMinutes)
                    put("netMinutes", r.netMinutes)
                    put("overtimeMinutes", r.overtimeMinutes)
                    put("shortageMinutes", r.shortageMinutes)
                    put("isManualOverride", r.isManualOverride)
                    put("notes", r.notes)
                    put("isDemoData", r.isDemoData)
                    put("createdAt", r.createdAt)
                    put("updatedAt", r.updatedAt)
                }
            )
        }
        root.put("records", recordsArr)

        val holidaysArr = JSONArray()
        holidays.forEach { h ->
            holidaysArr.put(
                JSONObject().apply {
                    put("dateKey", h.dateKey)
                    put("title", h.title)
                }
            )
        }
        root.put("holidays", holidaysArr)

        return root.toString(2)
    }

    fun parseFromJson(jsonString: String): Result<KarbanBackupPayload> = runCatching {
        val root = JSONObject(jsonString)
        require(root.has("records")) { "فایل پشتیبان معتبر نیست." }

        val recordsArr = root.getJSONArray("records")
        val records = mutableListOf<AttendanceRecord>()
        for (i in 0 until recordsArr.length()) {
            val obj = recordsArr.getJSONObject(i)
            val y = obj.getInt("jalaliYear")
            val m = obj.getInt("jalaliMonth")
            val d = obj.getInt("jalaliDay")
            val date = JalaliDate(y, m, d)
            val type = runCatching { RecordType.valueOf(obj.getString("recordType")) }
                .getOrDefault(RecordType.WORK)

            records.add(
                AttendanceRecord(
                    id = 0L,
                    date = date,
                    recordType = type,
                    arrivalMinutes = if (obj.has("arrivalMinutes") && !obj.isNull("arrivalMinutes"))
                        obj.getInt("arrivalMinutes") else null,
                    departureMinutes = if (obj.has("departureMinutes") && !obj.isNull("departureMinutes"))
                        obj.getInt("departureMinutes") else null,
                    breakMinutes = obj.optInt("breakMinutes", 0),
                    isOvernight = obj.optBoolean("isOvernight", false),
                    leaveMinutes = obj.optInt("leaveMinutes", 0),
                    netMinutes = obj.optInt("netMinutes", 0),
                    overtimeMinutes = obj.optInt("overtimeMinutes", 0),
                    shortageMinutes = obj.optInt("shortageMinutes", 0),
                    isManualOverride = obj.optBoolean("isManualOverride", false),
                    notes = obj.optString("notes", ""),
                    isDemoData = obj.optBoolean("isDemoData", false),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }

        val holidays = mutableListOf<CustomHoliday>()
        if (root.has("holidays")) {
            val hArr = root.getJSONArray("holidays")
            for (i in 0 until hArr.length()) {
                val obj = hArr.getJSONObject(i)
                val key = obj.getString("dateKey")
                if (JalaliDate.parseKey(key) != null) {
                    holidays.add(
                        CustomHoliday(
                            dateKey = key,
                            title = obj.optString("title", "تعطیل رسمی")
                        )
                    )
                }
            }
        }

        val parsedSettings = if (root.has("settings")) {
            val sObj = root.getJSONObject("settings")
            val defaults = WorkSettings()
            val workDays = mutableSetOf<Int>()
            sObj.optJSONArray("workingDays")?.let { arr ->
                for (i in 0 until arr.length()) workDays.add(arr.getInt(i))
            }
            val weekEnds = mutableSetOf<Int>()
            sObj.optJSONArray("weekendDays")?.let { arr ->
                for (i in 0 until arr.length()) weekEnds.add(arr.getInt(i))
            }
            val customMap = mutableMapOf<Int, Int>()
            sObj.optJSONObject("customScheduleMinutes")?.let { cObj ->
                cObj.keys().forEach { k ->
                    k.toIntOrNull()?.let { day -> customMap[day] = cObj.optInt(k, 480) }
                }
            }
            WorkSettings(
                dailyRequiredMinutes = sObj.optInt("dailyRequiredMinutes", defaults.dailyRequiredMinutes),
                workingDays = workDays.ifEmpty { defaults.workingDays },
                weekendDays = weekEnds.ifEmpty { defaults.weekendDays },
                useCustomSchedule = sObj.optBoolean("useCustomSchedule", defaults.useCustomSchedule),
                customScheduleMinutes = customMap.ifEmpty { defaults.customScheduleMinutes },
                overtimeRule = runCatching {
                    OvertimeRule.valueOf(sObj.optString("overtimeRule", defaults.overtimeRule.name))
                }.getOrDefault(defaults.overtimeRule),
                overtimeThresholdMinutes = sObj.optInt("overtimeThresholdMinutes", defaults.overtimeThresholdMinutes),
                countHolidayWorkAsOvertime = sObj.optBoolean("countHolidayWorkAsOvertime", defaults.countHolidayWorkAsOvertime),
                annualLeaveQuotaDays = sObj.optInt("annualLeaveQuotaDays", defaults.annualLeaveQuotaDays),
                dateFormat = runCatching {
                    JalaliDateFormat.valueOf(sObj.optString("dateFormat", defaults.dateFormat.name))
                }.getOrDefault(defaults.dateFormat),
                isDemoModeEnabled = false
            )
        } else null

        KarbanBackupPayload(records = records, holidays = holidays, settings = parsedSettings)
    }

    fun exportMonthlyReportCsv(
        summary: MonthlyReportSummary,
        dateFormat: JalaliDateFormat
    ): String {
        val sb = StringBuilder()
        // UTF-8 BOM for proper Persian rendering in Excel
        sb.append('\uFEFF')
        val monthName = JalaliDate.MONTH_NAMES[summary.month - 1]
        sb.appendLine("گزارش ماهانه کاربان,${csvEscape("$monthName ${PersianFormatters.toPersianDigits(summary.year)}")}")
        sb.appendLine("مجموع کارکرد,${csvEscape(PersianFormatters.formatDurationCompact(summary.totalWorkMinutes))}")
        sb.appendLine("مجموع اضافه‌کاری,${csvEscape(PersianFormatters.formatDurationCompact(summary.totalOvertimeMinutes))}")
        sb.appendLine("مجموع کسری کار,${csvEscape(PersianFormatters.formatDurationCompact(summary.totalShortageMinutes))}")
        sb.appendLine("روزهای حضور,${summary.attendanceDays}")
        sb.appendLine("روزهای غیبت,${summary.totalAbsenceDays}")
        sb.appendLine("مرخصی استحقاقی (روز),${summary.annualLeaveDays}")
        sb.appendLine("مرخصی استعلاجی (روز),${summary.medicalLeaveDays}")
        sb.appendLine("مرخصی ساعتی,${csvEscape(PersianFormatters.formatDurationCompact(summary.hourlyLeaveMinutes))}")
        sb.appendLine("ماموریت کاری (روز),${summary.businessTripDays}")
        sb.appendLine()
        sb.appendLine("تاریخ,روز هفته,نوع ثبت,ساعت ورود,ساعت خروج,استراحت (دقیقه),شیفت شبانه,کارکرد خالص,اضافه‌کاری,کسری کار,مدت مرخصی ساعتی,اصلاح دستی,یادداشت")

        for (r in summary.records) {
            val dateStr = r.date.format(dateFormat)
            val weekday = r.date.weekdayName()
            val arrival = r.arrivalMinutes?.let { PersianFormatters.formatTimeOfDay(it) } ?: "-"
            val departure = r.departureMinutes?.let { PersianFormatters.formatTimeOfDay(it) } ?: "-"
            val net = if (r.recordType == RecordType.WORK) PersianFormatters.formatDurationCompact(r.netMinutes) else "-"
            val ot = if (r.recordType == RecordType.WORK) PersianFormatters.formatDurationCompact(r.overtimeMinutes) else "-"
            val sh = if (r.recordType == RecordType.WORK) PersianFormatters.formatDurationCompact(r.shortageMinutes) else "-"
            val leave = if (r.recordType == RecordType.HOURLY_LEAVE) PersianFormatters.formatDurationCompact(r.leaveMinutes) else "-"
            val overnight = if (r.isOvernight) "بله" else "خیر"
            val manual = if (r.isManualOverride) "بله" else "خیر"
            sb.appendLine(
                listOf(
                    csvEscape(dateStr),
                    csvEscape(weekday),
                    csvEscape(r.recordType.titleFa),
                    csvEscape(arrival),
                    csvEscape(departure),
                    r.breakMinutes.toString(),
                    csvEscape(overnight),
                    csvEscape(net),
                    csvEscape(ot),
                    csvEscape(sh),
                    csvEscape(leave),
                    csvEscape(manual),
                    csvEscape(r.notes)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
