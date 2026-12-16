package com.example.studenthubapp;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * Tests for QuickAddParser, using the examples in its top comment.
 * Today is fixed to Wednesday 2026-12-16, so "tomorrow" and "on tuesday" always mean the same day.
 */
public class QuickAddParserTest {

    private static final String TODAY = "2026-12-16";
    private static final double DELTA = 0.0001;

    /** Parses one line and checks the four parts of the answer. */
    private static void check(String text, String type, String subject, String date, double score) {
        QuickAddParser.Result result = QuickAddParser.parse(text, TODAY);
        assertEquals(text, type, result.type);
        assertEquals(text, subject, result.subject);
        assertEquals(text, date, result.date);
        assertEquals(text, score, result.score, DELTA);
    }

    @Test
    public void exams() {
        check("מבחן במתמטיקה ב-12/1", QuickAddParser.TYPE_EXAM, "מתמטיקה", "2027-01-12", 0);
        check("exam in math on 12/1", QuickAddParser.TYPE_EXAM, "Math", "2027-01-12", 0);
        check("בוחן באנגלית מחר", QuickAddParser.TYPE_EXAM, "אנגלית", "2026-12-17", 0);
        check("quiz in physics tomorrow", QuickAddParser.TYPE_EXAM, "Physics", "2026-12-17", 0);
        check("מבחן מתכונת בהיסטוריה ביום שלישי", QuickAddParser.TYPE_EXAM, "היסטוריה", "2026-12-22", 0);
        check("history test on wednesday", QuickAddParser.TYPE_EXAM, "History", "2026-12-23", 0);
        check("מבחן בכלכלה מחרתיים", QuickAddParser.TYPE_EXAM, "כלכלה", "2026-12-18", 0);
        check("midterm in economics", QuickAddParser.TYPE_EXAM, "Economics", null, 0);
        check("בגרות באזרחות 3/2/27", QuickAddParser.TYPE_EXAM, "אזרחות", "2027-02-03", 0);
        check("מבחן בפיזיקה בחמישי", QuickAddParser.TYPE_EXAM, "פיזיקה", "2026-12-17", 0);
    }

    @Test
    public void projects() {
        check("עבודה בספרות להגיש ב-20.12", QuickAddParser.TYPE_PROJECT, "ספרות", "2026-12-20", 0);
        check("submit cs project 5/1/2027", QuickAddParser.TYPE_PROJECT, "Computer Science", "2027-01-05", 0);
        check("ש״ב בלשון ליום ה׳", QuickAddParser.TYPE_PROJECT, "לשון", "2026-12-17", 0);
        check("homework for english due today", QuickAddParser.TYPE_PROJECT, "English", "2026-12-16", 0);
        check("עבודת בגרות במדעי המחשב", QuickAddParser.TYPE_PROJECT, "מדעי המחשב", null, 0);
        check("פרויקט סייבר ב-31/12", QuickAddParser.TYPE_PROJECT, "סייבר", "2026-12-31", 0);
    }

    @Test
    public void grades() {
        check("קיבלתי 92 במבחן בכימיה", QuickAddParser.TYPE_GRADE, "כימיה", "2026-12-16", 92);
        check("got 85 in biology yesterday", QuickAddParser.TYPE_GRADE, "Biology", "2026-12-15", 85);
        check("scored 77.5 on the arabic quiz on monday", QuickAddParser.TYPE_GRADE, "Arabic", "2026-12-14", 77.5);
        check("ציון 100 בתנ״ך", QuickAddParser.TYPE_GRADE, "תנ״ך", "2026-12-16", 100);
    }

    @Test
    public void gradeWordWithoutNumber_isNotAGrade() {
        check("got the math test back", QuickAddParser.TYPE_EXAM, "Math", null, 0);
        check("קיבלתי עבודה בגאוגרפיה", QuickAddParser.TYPE_PROJECT, "גאוגרפיה", null, 0);
    }

    @Test
    public void impossibleDate_hasNoDate() {
        check("test 31/2", QuickAddParser.TYPE_EXAM, "", null, 0);
    }

    @Test
    public void notUnderstood_returnsNull() {
        assertNull(QuickAddParser.parse("buy milk", TODAY));
        assertNull(QuickAddParser.parse("   ", TODAY));
        assertNull(QuickAddParser.parse(null, TODAY));
    }

    @Test
    public void titleIsTheTrimmedText() {
        assertEquals("exam in math", QuickAddParser.parse("  exam in math  ", TODAY).title);
    }
}
