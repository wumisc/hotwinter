package io.github.wumisc.hotwinter.service;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** 占空比清洗：异常值不能把工作线程写成死循环或空转。 */
public class HeatingServiceDutyTest {

    @Test
    public void clampsToUnitRange() {
        assertEquals(0f, HeatingService.sanitizeDuty(-0.5f), 0f);
        assertEquals(1f, HeatingService.sanitizeDuty(1.7f), 0f);
        assertEquals(0.42f, HeatingService.sanitizeDuty(0.42f), 0f);
    }

    @Test
    public void nonFiniteBecomesZero() {
        assertEquals(0f, HeatingService.sanitizeDuty(Float.NaN), 0f);
        assertEquals(0f, HeatingService.sanitizeDuty(Float.POSITIVE_INFINITY), 0f);
        assertEquals(0f, HeatingService.sanitizeDuty(Float.NEGATIVE_INFINITY), 0f);
    }
}
