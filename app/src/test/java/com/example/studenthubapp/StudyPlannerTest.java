package com.example.studenthubapp;

import org.junit.Test;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/** Tests for StudyPlanner. Today is fixed to Wednesday 2026-12-16 so the answers never change. */
public class StudyPlannerTest {

    private static final String TODAY = "2026-12-16";

    @Test
    public void noSessions_noPlan() {
        assertTrue(StudyPlanner.plan(TODAY, "2026-12-30", 0).isEmpty());
    }

    @Test
    public void examTomorrowOrPassed_noPlan() {
        assertTrue(StudyPlanner.plan(TODAY, "2026-12-17", 3).isEmpty());
        assertTrue(StudyPlanner.plan(TODAY, "2026-12-10", 3).isEmpty());
    }

    @Test
    public void brokenDate_noPlan() {
        assertTrue(StudyPlanner.plan(TODAY, "soon", 3).isEmpty());
    }

    @Test
    public void fewFreeDays_studyOnEachOne_skippingShabbat() {
        // Exam on Monday 21/12. Free days: Thu 17, Fri 18, (Sat 19 skipped), Sun 20.
        List<String> plan = StudyPlanner.plan(TODAY, "2026-12-21", 5);
        assertEquals(Arrays.asList("2026-12-17", "2026-12-18", "2026-12-20"), plan);
    }

    @Test
    public void manyFreeDays_spreadOut_lastOneIsTheDayBefore() {
        List<String> plan = StudyPlanner.plan(TODAY, "2027-01-01", 4);
        assertEquals(4, plan.size());
        assertEquals("2026-12-31", plan.get(3)); // the day before the exam
        for (int i = 0; i < plan.size(); i++) {
            assertNotEquals(Calendar.SATURDAY, DateUtils.dayOfWeek(plan.get(i)));
            if (i > 0) {
                assertTrue(plan.get(i - 1).compareTo(plan.get(i)) < 0); // sorted, no repeats
            }
        }
    }
}
