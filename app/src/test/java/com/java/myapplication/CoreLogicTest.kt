package com.java.myapplication

import com.java.myapplication.data.backup.BackupCodec
import com.java.myapplication.data.model.DailyCheckIn
import com.java.myapplication.data.model.HabitItem
import com.java.myapplication.data.model.HabitRecord
import com.java.myapplication.data.storage.AppData
import com.java.myapplication.domain.Shift
import com.java.myapplication.domain.ShiftCalculator
import com.java.myapplication.domain.StatsCalculator
import com.java.myapplication.domain.StatsRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ShiftCalculatorTest {
    private val start: LocalDate = LocalDate.of(2026, 7, 20)

    @Test fun `first four weeks are day shift`() {
        assertEquals(Shift.DAY, ShiftCalculator.shiftOf(start, start, null))
        assertEquals(Shift.DAY, ShiftCalculator.shiftOf(start.plusDays(27), start, null))
    }

    @Test fun `next four weeks are night shift`() {
        assertEquals(Shift.NIGHT, ShiftCalculator.shiftOf(start.plusDays(28), start, null))
        assertEquals(Shift.NIGHT, ShiftCalculator.shiftOf(start.plusDays(55), start, null))
        assertEquals(Shift.DAY, ShiftCalculator.shiftOf(start.plusDays(56), start, null))
    }

    @Test fun `dates before start are inferred backwards`() {
        // 锚点前 28 天应为晚班（旧版交接文档示例）
        assertEquals(Shift.NIGHT, ShiftCalculator.shiftOf(start.minusDays(28), start, null))
        assertEquals(Shift.NIGHT, ShiftCalculator.shiftOf(start.minusDays(1), start, null))
        assertEquals(Shift.DAY, ShiftCalculator.shiftOf(start.minusDays(56), start, null))
    }

    @Test fun `future end date truncates, expired end date does not`() {
        val today = LocalDate.of(2026, 8, 1)
        val futureEnd = LocalDate.of(2026, 9, 1)
        assertNull(ShiftCalculator.shiftOf(LocalDate.of(2026, 9, 2), start, futureEnd, today))
        val expiredEnd = LocalDate.of(2026, 7, 1)
        assertEquals(
            Shift.DAY,
            ShiftCalculator.shiftOf(LocalDate.of(2026, 8, 2), start, expiredEnd, today)
        )
    }

    @Test fun `unconfigured returns null and next change is correct`() {
        assertNull(ShiftCalculator.shiftOf(start, null, null))
        assertEquals(
            start.plusDays(28),
            ShiftCalculator.nextChange(start, start, null)
        )
    }
}

class StatsCalculatorTest {
    private val today: LocalDate = LocalDate.of(2026, 8, 15)

    @Test fun `current streak has grace for today`() {
        val dates = setOf(today.minusDays(1), today.minusDays(2), today.minusDays(3))
        assertEquals(3, StatsCalculator.currentStreak(dates, today))
        assertEquals(4, StatsCalculator.currentStreak(dates + today, today))
        assertEquals(0, StatsCalculator.currentStreak(setOf(today.minusDays(2)), today))
    }

    @Test fun `best streak finds longest run`() {
        val dates = setOf(
            today, today.minusDays(1),
            today.minusDays(5), today.minusDays(6), today.minusDays(7), today.minusDays(8)
        )
        assertEquals(4, StatsCalculator.bestStreak(dates))
        assertEquals(0, StatsCalculator.bestStreak(emptySet()))
    }

    @Test fun `month rate excludes future days`() {
        val habit = HabitItem(id = 1, name = "喝水", type = "COUNT")
        val records = (1..15).map { day ->
            HabitRecord(
                habitId = 1,
                date = LocalDate.of(2026, 8, day).toString(),
                timestamp = day.toLong(),
                value = "2"
            )
        }
        val stats = StatsCalculator.habitStats(
            AppData(listOf(habit), records, emptyList()), StatsRange.MONTH, today
        ).single()
        assertEquals(15, stats.elapsedDays) // 8 月 1~15 日，而非整月 31 天
        assertEquals(15, stats.activeDays)
        assertEquals(30, stats.total)
        assertEquals(1f, stats.rate)
    }

    @Test fun `year trend aggregates by month`() {
        val habit = HabitItem(id = 1, name = "运动", type = "SWITCH")
        val records = listOf(
            HabitRecord(habitId = 1, date = "2026-01-03", timestamp = 1, value = "true"),
            HabitRecord(habitId = 1, date = "2026-08-10", timestamp = 2, value = "true")
        )
        val trend = StatsCalculator.trend(
            AppData(listOf(habit), records, emptyList()), StatsRange.YEAR, today
        )
        assertEquals(12, trend.size)
        assertEquals(1, trend[0].value)
        assertEquals(1, trend[7].value)
        assertTrue(trend[7].isCurrent)
    }
}

class BackupCodecTest {
    private val habit = HabitItem(id = 7, name = "喝水,温水", type = "COUNT", icon = "💧")

    @Test fun `round trip preserves data`() {
        val data = AppData(
            habits = listOf(habit),
            records = listOf(
                HabitRecord(habitId = 7, date = "2026-08-01", timestamp = 100, value = "3")
            ),
            checkIns = listOf(DailyCheckIn(date = "2026-08-01"))
        )
        val parsed = BackupCodec.parseAndValidate(BackupCodec.encode(data)).getOrThrow()
        assertEquals(1, parsed.habits.size)
        assertEquals("喝水,温水", parsed.habits.single().name)
        assertEquals(1, parsed.records.size)
        assertEquals(1, parsed.checkIns.size)
    }

    @Test fun `legacy v3 backup without schemaVersion is accepted`() {
        val legacy = """
            {"habits":[{"id":1,"name":"运动","type":"SWITCH","icon":"💪","color":6139189,"sortOrder":0,"createdAt":1}],
             "records":[{"id":2,"habitId":1,"date":"2026-08-01","timestamp":100,"value":"true"}],
             "checkIns":[],"exportTime":123}
        """.trimIndent()
        val parsed = BackupCodec.parseAndValidate(legacy).getOrThrow()
        assertEquals("运动", parsed.habits.single().name)
    }

    @Test fun `invalid backups are rejected before touching data`() {
        assertTrue(BackupCodec.parseAndValidate("").isFailure)
        assertTrue(BackupCodec.parseAndValidate("not json").isFailure)
        assertTrue(BackupCodec.parseAndValidate("""{"habits":[]}""").isFailure)
        // 记录指向不存在的习惯
        val orphan = """
            {"habits":[],"records":[{"id":1,"habitId":99,"date":"2026-08-01","timestamp":1,"value":"1"}],
             "checkIns":[],"exportTime":1}
        """.trimIndent()
        assertTrue(BackupCodec.parseAndValidate(orphan).isFailure)
    }

    @Test fun `duplicate day records keep latest`() {
        val json = """
            {"habits":[{"id":1,"name":"喝水","type":"COUNT","icon":"💧","color":1,"sortOrder":0,"createdAt":1}],
             "records":[
               {"id":1,"habitId":1,"date":"2026-08-01","timestamp":100,"value":"1"},
               {"id":2,"habitId":1,"date":"2026-08-01","timestamp":200,"value":"5"}],
             "checkIns":[],"exportTime":1}
        """.trimIndent()
        val parsed = BackupCodec.parseAndValidate(json).getOrThrow()
        assertEquals(1, parsed.records.size)
        assertEquals("5", parsed.records.single().value)
    }

    @Test fun `csv escapes commas and quotes`() {
        val data = AppData(
            habits = listOf(habit),
            records = listOf(
                HabitRecord(habitId = 7, date = "2026-08-01", timestamp = 0, value = "3")
            ),
            checkIns = emptyList()
        )
        val csv = BackupCodec.toCsv(data)
        assertTrue(csv.contains("\"喝水,温水\""))
    }
}
