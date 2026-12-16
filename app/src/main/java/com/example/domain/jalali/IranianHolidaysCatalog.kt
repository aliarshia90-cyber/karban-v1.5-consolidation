package com.example.domain.jalali

enum class OccasionCategory(val labelFa: String) {
    OFFICIAL_SOLAR_HOLIDAY("تعطیل رسمی (تقویم شمسی)"),
    OFFICIAL_LUNAR_HOLIDAY("تعطیل رسمی (مناسبت قمری)"),
    NATIONAL_CULTURAL_OCCASION("مناسبت ملی و فرهنگی"),
    RELIGIOUS_OCCASION("مناسبت مذهبی"),
    USER_CUSTOM_HOLIDAY("تعطیل ثبت‌شده توسط شما")
}

data class CalendarOccasion(
    val title: String,
    val category: OccasionCategory,
    val isPublicHoliday: Boolean,
    val isLunarCalendarDerived: Boolean = false
)

data class DayHolidayStatus(
    val date: JalaliDate,
    val isFriday: Boolean,
    val isOfficialHoliday: Boolean,
    val isCustomHoliday: Boolean,
    val occasions: List<CalendarOccasion>
) {
    val isHolidayOverall: Boolean
        get() = isOfficialHoliday || isCustomHoliday
}

/**
 * Maintainable local Iranian holidays & occasions catalog.
 * - Fixed Solar Hijri holidays follow Iran's official calendar rules deterministically for all years.
 * - Lunar Hijri occasions are derived offline using standard tabular Islamic Hijri JDN conversion
 *   and clearly labeled so users can override any moon-sighting 1-day shift via custom holidays.
 */
object IranianHolidaysCatalog {

    private data class FixedSolarEntry(
        val month: Int,
        val day: Int,
        val title: String,
        val isPublicHoliday: Boolean
    )

    private data class FixedLunarEntry(
        val month: Int,
        val day: Int,
        val title: String,
        val isPublicHoliday: Boolean
    )

    private val FIXED_SOLAR_ENTRIES = listOf(
        // Official Public Holidays
        FixedSolarEntry(1, 1, "جشن نوروز (آغاز سال نو)", true),
        FixedSolarEntry(1, 2, "عید نوروز", true),
        FixedSolarEntry(1, 3, "عید نوروز", true),
        FixedSolarEntry(1, 4, "عید نوروز", true),
        FixedSolarEntry(1, 12, "روز جمهوری اسلامی ایران", true),
        FixedSolarEntry(1, 13, "روز طبیعت (سیزده‌بدر)", true),
        FixedSolarEntry(3, 14, "رحلت حضرت امام خمینی (ره)", true),
        FixedSolarEntry(3, 15, "قیام خونین ۱۵ خرداد", true),
        FixedSolarEntry(11, 22, "پیروزی انقلاب اسلامی ایران", true),
        FixedSolarEntry(12, 29, "روز ملی شدن صنعت نفت ایران", true),

        // Major National & Cultural Occasions (non-holiday)
        FixedSolarEntry(1, 6, "زادروز اشوزرتشت / روز امید", false),
        FixedSolarEntry(2, 10, "روز ملی خلیج فارس", false),
        FixedSolarEntry(2, 25, "روز بزرگداشت حکیم ابوالقاسم فردوسی و پاسداشت زبان فارسی", false),
        FixedSolarEntry(7, 1, "آغاز پاییز / جشن مهرگان", false),
        FixedSolarEntry(9, 16, "روز دانشجو", false),
        FixedSolarEntry(9, 30, "شب یلدا (چله)", false),
        FixedSolarEntry(11, 10, "جشن سده", false),
        FixedSolarEntry(12, 5, "روز مهندس / بزرگداشت خواجه نصیرالدین طوسی", false)
    )

    private val FIXED_LUNAR_ENTRIES = listOf(
        FixedLunarEntry(1, 9, "تاسوعای حسینی", true),
        FixedLunarEntry(1, 10, "عاشورای حسینی", true),
        FixedLunarEntry(2, 20, "اربعین حسینی", true),
        FixedLunarEntry(2, 28, "رحلت حضرت رسول اکرم (ص) و شهادت امام حسن مجتبی (ع)", true),
        FixedLunarEntry(2, 30, "شهادت امام رضا (ع) (در ماه ۳۰ روزه صفر)", true),
        FixedLunarEntry(3, 8, "شهادت امام حسن عسکری (ع)", true),
        FixedLunarEntry(3, 17, "میلاد حضرت رسول اکرم (ص) و امام جعفر صادق (ع)", true),
        FixedLunarEntry(6, 3, "شهادت حضرت فاطمه زهرا (س)", true),
        FixedLunarEntry(7, 13, "ولادت امام علی (ع) و روز پدر", true),
        FixedLunarEntry(7, 27, "مبعث حضرت رسول اکرم (ص)", true),
        FixedLunarEntry(8, 15, "ولادت حضرت مهدی (عج) / نیمه شعبان", true),
        FixedLunarEntry(9, 21, "شهادت حضرت علی (ع)", true),
        FixedLunarEntry(10, 1, "عید سعید فطر", true),
        FixedLunarEntry(10, 2, "تعطیل عید سعید فطر", true),
        FixedLunarEntry(10, 25, "شهادت امام جعفر صادق (ع)", true),
        FixedLunarEntry(12, 10, "عید سعید قربان", true),
        FixedLunarEntry(12, 18, "عید سعید غدیر خم", true)
    )

    fun evaluateDay(
        date: JalaliDate,
        customHolidayTitle: String?
    ): DayHolidayStatus {
        val occasions = mutableListOf<CalendarOccasion>()

        FIXED_SOLAR_ENTRIES
            .filter { it.month == date.month && it.day == date.day }
            .forEach { entry ->
                occasions.add(
                    CalendarOccasion(
                        title = entry.title,
                        category = if (entry.isPublicHoliday) {
                            OccasionCategory.OFFICIAL_SOLAR_HOLIDAY
                        } else {
                            OccasionCategory.NATIONAL_CULTURAL_OCCASION
                        },
                        isPublicHoliday = entry.isPublicHoliday
                    )
                )
            }

        val (lYear, lMonth, lDay) = julianDayToIslamic(date.toJulianDayNumber())
        // Note: 29/30 Safar handling when Safar has 29 days in tabular calendar
        val lunarMonthDays = islamicMonthDays(lYear, lMonth)
        FIXED_LUNAR_ENTRIES.forEach { entry ->
            val matched = (entry.month == lMonth && entry.day == lDay) ||
                (entry.month == 2 && entry.day == 30 && lMonth == 2 && lunarMonthDays == 29 && lDay == 29)
            if (matched) {
                occasions.add(
                    CalendarOccasion(
                        title = entry.title,
                        category = if (entry.isPublicHoliday) {
                            OccasionCategory.OFFICIAL_LUNAR_HOLIDAY
                        } else {
                            OccasionCategory.RELIGIOUS_OCCASION
                        },
                        isPublicHoliday = entry.isPublicHoliday,
                        isLunarCalendarDerived = true
                    )
                )
            }
        }

        if (customHolidayTitle != null) {
            occasions.add(
                CalendarOccasion(
                    title = customHolidayTitle,
                    category = OccasionCategory.USER_CUSTOM_HOLIDAY,
                    isPublicHoliday = true
                )
            )
        }

        val isFriday = date.persianDayOfWeek() == 6
        val isOfficial = occasions.any { it.isPublicHoliday }

        return DayHolidayStatus(
            date = date,
            isFriday = isFriday,
            isOfficialHoliday = isOfficial,
            isCustomHoliday = customHolidayTitle != null,
            occasions = occasions
        )
    }

    /**
     * Pure-Kotlin Tabular Islamic Hijri conversion from Julian Day Number (epoch JDN 1948440).
     */
    fun julianDayToIslamic(jdn: Long): Triple<Int, Int, Int> {
        val l = jdn - 1948440L + 10632L
        val n = (l - 1L) / 10631L
        val l1 = l - 10631L * n + 354L
        val j = ((10985L - l1) / 5316L) * ((50L * l1) / 17719L) +
            (l1 / 5670L) * ((43L * l1) / 15238L)
        val l2 = l1 - ((30L - j) / 15L) * ((17719L * j) / 50L) -
            (j / 16L) * ((15238L * j) / 43L) + 29L
        val month = ((24L * l2) / 709L).toInt()
        val day = (l2 - (709L * month) / 24L).toInt()
        val year = (30L * n + j - 30L).toInt()
        return Triple(year, month, day)
    }

    private fun isIslamicLeapYear(year: Int): Boolean =
        ((11 * year + 14) % 30) < 11

    private fun islamicMonthDays(year: Int, month: Int): Int = when {
        month == 12 && isIslamicLeapYear(year) -> 30
        month % 2 == 1 -> 30
        else -> 29
    }
}
