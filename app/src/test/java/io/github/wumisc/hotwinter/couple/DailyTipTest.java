package io.github.wumisc.hotwinter.couple;

import org.junit.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class DailyTipTest {

    @Test
    public void countIsAtLeastTwoMonths() {
        assertTrue("至少准备两个月的量，实际 " + DailyTip.count(), DailyTip.count() >= 60);
    }

    @Test
    public void sameDayAlwaysReturnsSameTip() {
        long day = LocalDate.of(2026, 12, 25).toEpochDay();
        assertEquals(DailyTip.forEpochDay(day), DailyTip.forEpochDay(day));
        assertEquals(DailyTip.forEpochDay(day), DailyTip.forEpochDay(day + DailyTip.count() * 7L));
    }

    @Test
    public void fullCycleHasNoRepeats() {
        long start = LocalDate.of(2026, 12, 25).toEpochDay();
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < DailyTip.count(); i++) {
            String tip = DailyTip.forEpochDay(start + i);
            assertTrue("周期内第 " + i + " 天重复了：" + tip, seen.add(tip));
        }
        assertEquals(DailyTip.count(), seen.size());
    }

    @Test
    public void consecutiveDaysNeverRepeat() {
        long start = LocalDate.of(2026, 1, 1).toEpochDay();
        String previous = DailyTip.forEpochDay(start);
        for (int i = 1; i <= DailyTip.count() * 3; i++) {
            String tip = DailyTip.forEpochDay(start + i);
            assertNotEquals("第 " + i + " 天和前一天重复", previous, tip);
            previous = tip;
        }
    }

    @Test
    public void negativeEpochDaysAreSafe() {
        String tip = DailyTip.forEpochDay(-1L);
        assertNotNull(tip);
        assertFalse(tip.isEmpty());
        assertNotEquals(tip, DailyTip.forEpochDay(0L));
    }

    @Test
    public void instantUsesGivenTimeZone() {
        ZoneId shanghai = ZoneId.of("Asia/Shanghai");
        long beforeMidnight = LocalDate.of(2026, 12, 24)
                .atTime(23, 30).atZone(shanghai).toInstant().toEpochMilli();
        long afterMidnight = LocalDate.of(2026, 12, 25)
                .atTime(0, 30).atZone(shanghai).toInstant().toEpochMilli();
        assertEquals(DailyTip.forEpochDay(LocalDate.of(2026, 12, 24).toEpochDay()),
                DailyTip.forInstant(beforeMidnight, shanghai));
        assertEquals(DailyTip.forEpochDay(LocalDate.of(2026, 12, 25).toEpochDay()),
                DailyTip.forInstant(afterMidnight, shanghai));
        assertNotEquals(DailyTip.forInstant(beforeMidnight, shanghai),
                DailyTip.forInstant(afterMidnight, shanghai));
    }

    @Test
    public void todayMatchesSystemLocalDate() {
        assertEquals(DailyTip.forEpochDay(DailyTip.todayEpochDay()), DailyTip.today());
        assertEquals(DailyTip.forInstant(System.currentTimeMillis(), ZoneId.systemDefault()),
                DailyTip.today());
    }

    @Test
    public void tipsAreUniqueAndReadLikeGrandpa() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < DailyTip.count(); i++) {
            String tip = DailyTip.forEpochDay(i);
            assertNotNull("第 " + i + " 条为空", tip);
            assertFalse("第 " + i + " 条是空白", tip.trim().isEmpty());
            assertTrue("太短：" + tip, tip.length() >= 20);
            assertTrue("太长：" + tip, tip.length() <= 50);
            assertTrue("文案重复：" + tip, seen.add(tip));
            assertTrue("缺少句号收尾：" + tip, tip.endsWith("。"));
            assertFalse("混入英文标点：" + tip, tip.contains(",") || tip.contains("."));
        }
    }
}