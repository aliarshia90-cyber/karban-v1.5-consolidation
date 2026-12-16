package com.example.domain.jalali

import java.util.Calendar
import java.util.TimeZone

enum class JalaliDateFormat(val label: String, val example: String) {
    NUMERIC_SLASH("عددی با اسلش", "۱۴۰۵/۰۹/۱۶"),
    FULL_TEXT("متنی کامل", "۱۶ آذر ۱۴۰۵"),
    WEEKDAY_FULL("نام روز و تاریخ کامل", "دوشنبه، ۱۶ آذر ۱۴۰۵")
}

data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<JalaliDate> {

    init {
        require(month in 1..12) { "Invalid Jalali month: $month" }
        val maxDays = daysInMonth(year, month)
        require(day in 1..maxDays) { "Invalid Jalali day $day for $year/$month" }
    }

    val key: String
        get() = "%04d-%02d-%02d".format(year, month, day)

    val monthName: String
        get() = MONTH_NAMES[month - 1]

    /**
     * Returns Persian weekday index: 0 = Saturday (شنبه) ... 6 = Friday (جمعه)
     */
    fun persianDayOfWeek(): Int {
        val jdn = toJulianDayNumber()
        // JDN 0 was Monday. (jdn + 2) % 7: Sat=0, Sun=1, Mon=2, Tue=3, Wed=4, Thu=5, Fri=6
        return (((jdn + 2L) % 7L + 7L) % 7L).toInt()
    }

    fun weekdayName(): String = WEEKDAY_NAMES[persianDayOfWeek()]

    fun weekdayShortName(): String = WEEKDAY_SHORT_NAMES[persianDayOfWeek()]

    fun format(format: JalaliDateFormat = JalaliDateFormat.NUMERIC_SLASH): String {
        val y = PersianFormatters.toPersianDigits(year.toString().padStart(4, '0'))
        val m = PersianFormatters.toPersianDigits(month.toString().padStart(2, '0'))
        val d = PersianFormatters.toPersianDigits(day.toString().padStart(2, '0'))
        val dayNoPad = PersianFormatters.toPersianDigits(day.toString())
        return when (format) {
            JalaliDateFormat.NUMERIC_SLASH -> "$y/$m/$d"
            JalaliDateFormat.FULL_TEXT -> "$dayNoPad $monthName $y"
            JalaliDateFormat.WEEKDAY_FULL -> "${weekdayName()}، $dayNoPad $monthName $y"
        }
    }

    fun plusDays(days: Int): JalaliDate = fromJulianDayNumber(toJulianDayNumber() + days)

    fun plusMonths(months: Int): JalaliDate {
        val totalMonths = (year * 12) + (month - 1) + months
        val newYear = Math.floorDiv(totalMonths, 12)
        val newMonth = Math.floorMod(totalMonths, 12) + 1
        val clampedDay = day.coerceAtMost(daysInMonth(newYear, newMonth))
        return JalaliDate(newYear, newMonth, clampedDay)
    }

    fun toJulianDayNumber(): Long {
        val (_, gy, march) = jalCal(year)
        return gregorianToJulianDay(gy, 3, march) +
            ((month - 1) * 31L) -
            ((month / 7) * (month - 7)).toLong() +
            day.toLong() - 1L
    }

    fun toGregorianTriple(): Triple<Int, Int, Int> = julianDayToGregorian(toJulianDayNumber())

    override fun compareTo(other: JalaliDate): Int {
        return compareValuesBy(this, other, JalaliDate::year, JalaliDate::month, JalaliDate::day)
    }

    companion object {
        private val BREAKS = intArrayOf(
            -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
            1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
        )

        val MONTH_NAMES = listOf(
            "فروردین", "اردیبهشت", "خرداد",
            "تیر", "مرداد", "شهریور",
            "مهر", "آبان", "آذر",
            "دی", "بهمن", "اسفند"
        )

        val WEEKDAY_NAMES = listOf(
            "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه"
        )

        val WEEKDAY_SHORT_NAMES = listOf(
            "ش", "ی", "د", "س", "چ", "پ", "ج"
        )

        fun today(timeZone: TimeZone = TimeZone.getDefault()): JalaliDate {
            val cal = Calendar.getInstance(timeZone)
            return fromGregorian(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun parseKey(key: String): JalaliDate? {
            val parts = key.trim().split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            return runCatching { JalaliDate(y, m, d) }.getOrNull()
        }

        /**
         * Official Roozbeh Pournader / Behdad Esfahbod (jalaali-js) solar calendar calculation.
         * Returns Triple(leapYearsSinceLastLeap, gregorianYear, marchDayOfFarvardin1)
         */
        private fun jalCal(jy: Int): Triple<Int, Int, Int> {
            val gy = jy + 621
            var leapJ = -14
            var jp = BREAKS[0]
            var jump = 0

            for (i in 1 until BREAKS.size) {
                val jm = BREAKS[i]
                jump = jm - jp
                if (jy < jm) break
                leapJ += (jump / 33) * 8 + (jump % 33) / 4
                jp = jm
            }

            var n = jy - jp
            leapJ += (n / 33) * 8 + ((n % 33) + 3) / 4
            if ((jump % 33) == 4 && (jump - n) == 4) {
                leapJ += 1
            }

            val leapG = (gy / 4) - (((gy / 100) + 1) * 3) / 4 - 150
            val march = 20 + leapJ - leapG

            if (jump - n < 6) {
                n = n - jump + ((jump + 4) / 33) * 33
            }
            var leap = (((n + 1) % 33) - 1) % 4
            if (leap == -1) leap = 4

            return Triple(leap, gy, march)
        }

        fun isLeapYear(year: Int): Boolean = jalCal(year).first == 0

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            in 1..6 -> 31
            in 7..11 -> 30
            12 -> if (isLeapYear(year)) 30 else 29
            else -> throw IllegalArgumentException("Invalid Jalali month: $month")
        }

        fun fromGregorian(gYear: Int, gMonth: Int, gDay: Int): JalaliDate {
            val jdn = gregorianToJulianDay(gYear, gMonth, gDay)
            return fromJulianDayNumber(jdn)
        }

        fun gregorianToJulianDay(year: Int, month: Int, day: Int): Long {
            val a = (14 - month) / 12
            val y = year + 4800 - a
            val m = month + 12 * a - 3
            return day.toLong() +
                (153L * m + 2L) / 5L +
                365L * y +
                y / 4L -
                y / 100L +
                y / 400L -
                32045L
        }

        fun julianDayToGregorian(jdn: Long): Triple<Int, Int, Int> {
            val a = jdn + 32044L
            val b = (4L * a + 3L) / 146097L
            val c = a - (146097L * b) / 4L
            val d = (4L * c + 3L) / 1461L
            val e = c - (1461L * d) / 4L
            val m = (5L * e + 2L) / 153L
            val day = (e - (153L * m + 2L) / 5L + 1L).toInt()
            val month = (m + 3L - 12L * (m / 10L)).toInt()
            val year = (100L * b + d - 4800L + m / 10L).toInt()
            return Triple(year, month, day)
        }

        fun fromJulianDayNumber(jdn: Long): JalaliDate {
            val gy = julianDayToGregorian(jdn).first
            var jy = gy - 621
            val (leap, _, march) = jalCal(jy)
            val jdn1f = gregorianToJulianDay(gy, 3, march)
            var k = (jdn - jdn1f).toInt()

            if (k >= 0) {
                if (k <= 185) {
                    val jm = 1 + k / 31
                    val jd = (k % 31) + 1
                    return JalaliDate(jy, jm, jd)
                } else {
                    k -= 186
                }
            } else {
                jy -= 1
                k += 179
                if (leap == 1) k += 1
            }
            val jm = 7 + k / 30
            val jd = (k % 30) + 1
            return JalaliDate(jy, jm, jd)
        }
    }
}

object PersianFormatters {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toPersianDigits(number: Int): String = toPersianDigits(number.toString())

    fun toLatinDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch - '۰')).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch - '٠')).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatTimeOfDay(totalMinutes: Int): String {
        val normalized = ((totalMinutes % 1440) + 1440) % 1440
        val h = normalized / 60
        val m = normalized % 60
        return toPersianDigits("%02d:%02d".format(h, m))
    }

    fun formatDurationCompact(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return toPersianDigits("%02d:%02d".format(h, m))
    }

    fun formatDurationWords(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return when {
            h == 0 && m == 0 -> "۰ ساعت"
            h > 0 && m == 0 -> "${toPersianDigits(h)} ساعت"
            h == 0 -> "${toPersianDigits(m)} دقیقه"
            else -> "${toPersianDigits(h)} ساعت و ${toPersianDigits(m)} دقیقه"
        }
    }

    fun formatDecimalDays(days: Double): String {
        val rounded = (days * 10).toInt()
        return if (rounded % 10 == 0) {
            toPersianDigits((rounded / 10).toString())
        } else {
            toPersianDigits("%.1f".format(days).replace('.', '٫'))
        }
    }
}
