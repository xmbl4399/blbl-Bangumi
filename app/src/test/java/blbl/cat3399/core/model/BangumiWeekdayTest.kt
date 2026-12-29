package blbl.cat3399.core.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class BangumiWeekdayTest {
    @Test
    fun idsFollowIso8601MondayFirst() {
        assertEquals(1, BangumiWeekday.MONDAY.id)
        assertEquals(3, BangumiWeekday.WEDNESDAY.id)
        assertEquals(7, BangumiWeekday.SUNDAY.id)
    }

    @Test
    fun fromIdResolvesEachDayAndFallsBackToMonday() {
        assertEquals(BangumiWeekday.MONDAY, BangumiWeekday.fromId(1))
        assertEquals(BangumiWeekday.SUNDAY, BangumiWeekday.fromId(7))
        assertEquals(BangumiWeekday.MONDAY, BangumiWeekday.fromId(0))
        assertEquals(BangumiWeekday.MONDAY, BangumiWeekday.fromId(99))
    }

    @Test
    fun fromCalendarDayOfWeekMapsSundayToSeven() {
        assertEquals(BangumiWeekday.SUNDAY, BangumiWeekday.fromCalendarDayOfWeek(Calendar.SUNDAY))
        assertEquals(BangumiWeekday.MONDAY, BangumiWeekday.fromCalendarDayOfWeek(Calendar.MONDAY))
        assertEquals(BangumiWeekday.SATURDAY, BangumiWeekday.fromCalendarDayOfWeek(Calendar.SATURDAY))
    }

    @Test
    fun orderFromGoesBackwardsStartingToday() {
        assertEquals(
            listOf(
                BangumiWeekday.WEDNESDAY,
                BangumiWeekday.TUESDAY,
                BangumiWeekday.MONDAY,
                BangumiWeekday.SUNDAY,
                BangumiWeekday.SATURDAY,
                BangumiWeekday.FRIDAY,
                BangumiWeekday.THURSDAY,
            ),
            BangumiWeekday.orderFrom(BangumiWeekday.WEDNESDAY),
        )
    }

    @Test
    fun orderFromWrapsAcrossWeekStartWhenTodayIsMonday() {
        assertEquals(
            listOf(
                BangumiWeekday.MONDAY,
                BangumiWeekday.SUNDAY,
                BangumiWeekday.SATURDAY,
                BangumiWeekday.FRIDAY,
                BangumiWeekday.THURSDAY,
                BangumiWeekday.WEDNESDAY,
                BangumiWeekday.TUESDAY,
            ),
            BangumiWeekday.orderFrom(BangumiWeekday.MONDAY),
        )
    }

    @Test
    fun orderFromAlwaysStartsWithTodayAndContainsEveryDayOnce() {
        BangumiWeekday.entries.forEach { today ->
            val order = BangumiWeekday.orderFrom(today)
            assertEquals(7, order.size)
            assertEquals(7, order.toSet().size)
            assertEquals(today, order.first())
        }
    }

    @Test
    fun weeklyGroupTitleMarksTodayAndCountsItems() {
        assertEquals("周三 · 今天 · 12部", BangumiWeekday.weeklyGroupTitle(BangumiWeekday.WEDNESDAY, isToday = true, itemCount = 12))
        assertEquals("周一 · 0部", BangumiWeekday.weeklyGroupTitle(BangumiWeekday.MONDAY, isToday = false, itemCount = 0))
    }
}
