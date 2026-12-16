package com.example.studenthubapp;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/*
 * QuickAddParser reads ONE line in Hebrew or English and guesses what the student wants to add:
 * an exam, a project (homework) or a grade. It is plain Java (no Android, no Firebase), so it can
 * be tested on a computer without a phone. It uses simple rules, not AI:
 *   1. Look for a written date (12/1, 12.1, 12-1, with or without a year) and cut it out of the text,
 *      so its numbers are not mistaken for a grade.
 *   2. Decide the type from keywords. A grade word ("got", "קיבלתי"...) wins only if there is also a
 *      number from 0 to 100. Otherwise the FIRST exam or project word in the sentence decides.
 *   3. Find the date: the written date, or today/tomorrow/day after tomorrow, or a day of the week.
 *   4. Find the subject from a list of known subjects, or take the word after "in"/"for"
 *      (English) or the word that starts with ב after the type word (Hebrew).
 *
 * Examples, with today = "2026-12-16" (a Wednesday). Output: type | subject | date | score
 *
 *  1. "מבחן במתמטיקה ב-12/1"            → exam | מתמטיקה | 2027-01-12 | 0   (12/1 already passed this year)
 *  2. "exam in math on 12/1"            → exam | Math | 2027-01-12 | 0
 *  3. "בוחן באנגלית מחר"                → exam | אנגלית | 2026-12-17 | 0
 *  4. "quiz in physics tomorrow"        → exam | Physics | 2026-12-17 | 0
 *  5. "מבחן מתכונת בהיסטוריה ביום שלישי" → exam | היסטוריה | 2026-12-22 | 0
 *  6. "history test on wednesday"       → exam | History | 2026-12-23 | 0   (today counts as next week)
 *  7. "עבודה בספרות להגיש ב-20.12"       → project | ספרות | 2026-12-20 | 0
 *  8. "submit cs project 5/1/2027"      → project | Computer Science | 2027-01-05 | 0
 *  9. "ש״ב בלשון ליום ה׳"               → project | לשון | 2026-12-17 | 0
 * 10. "קיבלתי 92 במבחן בכימיה"           → grade | כימיה | 2026-12-16 | 92  (no date → today)
 * 11. "got 85 in biology yesterday"     → grade | Biology | 2026-12-15 | 85
 * 12. "scored 77.5 on the arabic quiz on monday" → grade | Arabic | 2026-12-14 | 77.5 (grades look back)
 * 13. "ציון 100 בתנ״ך"                  → grade | תנ״ך | 2026-12-16 | 100
 * 14. "מבחן בכלכלה מחרתיים"             → exam | כלכלה | 2026-12-18 | 0   (not a known subject)
 * 15. "midterm in economics"            → exam | Economics | null | 0  (the screen asks for a date)
 * 16. "homework for english due today"  → project | English | 2026-12-16 | 0
 * 17. "בגרות באזרחות 3/2/27"            → exam | אזרחות | 2027-02-03 | 0
 * 18. "עבודת בגרות במדעי המחשב"         → project | מדעי המחשב | null | 0  ("עבודת" comes first)
 * 19. "got the math test back"          → exam | Math | null | 0   (a grade needs a number)
 * 20. "פרויקט סייבר ב-31/12"             → project | סייבר | 2026-12-31 | 0
 * 21. "מבחן בפיזיקה בחמישי"              → exam | פיזיקה | 2026-12-17 | 0
 * 22. "test 31/2"                       → exam |  | null | 0       (31/2 is not a real date)
 * 23. "buy milk"                        → null (no type word)
 * 24. "קיבלתי עבודה בגאוגרפיה"            → project | גאוגרפיה | null | 0 (no number, so not a grade)
 */
public class QuickAddParser {

    public static final String TYPE_EXAM = "exam";
    public static final String TYPE_PROJECT = "project";
    public static final String TYPE_GRADE = "grade";

    /** What the parser understood. */
    public static class Result {
        public String type;    // TYPE_EXAM, TYPE_PROJECT or TYPE_GRADE
        public String subject; // "" when we could not tell
        public String title;   // the original text, trimmed (used as the project title)
        public String date;    // "yyyy-MM-dd", or null when the text has no date
        public double score;   // only for grades

        @Override
        public String toString() {
            return type + " | " + subject + " | " + date + " | " + score;
        }
    }

    // ---------- Word lists (all lower case) ----------

    private static final String[] EXAM_WORDS = {
            "מבחן", "מבחנים", "בוחן", "מתכונת", "בגרות",
            "quiz", "exam", "test", "midterm"};

    private static final String[] PROJECT_WORDS = {
            "עבודה", "עבודת", "עבודות", "פרויקט", "להגיש", "הגשה", "הגשת", "שיעורי בית", "ש\"ב",
            "homework", "project", "assignment", "submit", "due"};

    private static final String[] GRADE_WORDS = {
            "קיבלתי", "קבלתי", "ציון", "got", "scored", "grade"};

    /** Each row: English name, Hebrew name, then every way of writing it. */
    private static final String[][] SUBJECTS = {
            {"Math", "מתמטיקה", "math", "maths", "mathematics", "מתמטיקה", "מתימטיקה"},
            {"English", "אנגלית", "english", "אנגלית"},
            {"Hebrew", "לשון", "hebrew", "לשון", "עברית"},
            {"History", "היסטוריה", "history", "היסטוריה"},
            {"Civics", "אזרחות", "civics", "אזרחות"},
            {"Bible", "תנ״ך", "bible", "tanakh", "tanach", "תנ\"ך", "תנך"},
            {"Literature", "ספרות", "literature", "ספרות"},
            {"Computer Science", "מדעי המחשב", "computer science", "cs", "מדעי המחשב", "מדמ\"ח"},
            {"Physics", "פיזיקה", "physics", "פיזיקה", "פיסיקה"},
            {"Chemistry", "כימיה", "chemistry", "כימיה"},
            {"Biology", "ביולוגיה", "biology", "ביולוגיה"},
            {"Arabic", "ערבית", "arabic", "ערבית"},
            {"Geography", "גאוגרפיה", "geography", "גאוגרפיה", "גיאוגרפיה"},
            {"Cyber", "סייבר", "cyber", "סייבר"}};

    // Calendar counts Sunday as 1 ... Saturday as 7, so the index in these arrays + 1 is the day.
    private static final String[] WEEKDAYS_EN = {
            "sunday", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday"};
    private static final String[] WEEKDAYS_HE = {
            "ראשון", "שני", "שלישי", "רביעי", "חמישי", "שישי", "שבת"};
    private static final String WEEKDAY_LETTERS_HE = "אבגדהוש"; // יום א = Sunday ... יום ש = Saturday

    /** Letters Hebrew glues to the front of a word: ב (in), ל (to), ה (the), ו (and)... */
    private static final String[] HEBREW_PREFIXES = {
            "ב", "ל", "ה", "ו", "מ", "ש", "וב", "ול", "וה", "ומ", "שב", "שה"};

    /** Words that start with ב but are not a subject ("ביום" = on the day). */
    private static final String[] NOT_SUBJECTS_HE = {
            "ביום", "בעוד", "בית", "בבית", "בשבוע", "בחודש", "בבוקר", "בערב", "בשעה", "בכיתה",
            "בסוף", "בתחילת", "בערך"};

    /** Words that can follow "in"/"for" but are not a subject. */
    private static final String[] NOT_SUBJECTS_EN = {
            "the", "a", "an", "my", "our", "class", "school", "today", "tomorrow", "yesterday",
            "next", "this", "two", "three", "days", "week"};

    // ---------- Patterns ----------

    // 12/1, 12.1, 12-1, optionally with /27 or /2027. (?<!\d) and (?!\d): not inside a longer number.
    private static final Pattern NUMERIC_DATE =
            Pattern.compile("(?<!\\d)(\\d{1,2})[./-](\\d{1,2})(?:[./-](\\d{4}|\\d{2}))?(?!\\d)");

    // A number such as 92 or 77.5 that is not part of a longer number.
    private static final Pattern NUMBER = Pattern.compile("(?<![\\d.])\\d{1,3}(?:\\.\\d+)?(?!\\d)");

    // "יום שלישי", "יום ג", "ביום ג'" (but not "היום ...", which means "today").
    private static final Pattern HEBREW_DAY = Pattern.compile(
            "(?<!ה)יום\\s*(ראשון|שני|שלישי|רביעי|חמישי|שישי|שבת|[אבגדהוש])(?![\\u05D0-\\u05EA])");

    // "בשלישי" = "on Tuesday", without the word יום.
    private static final Pattern HEBREW_DAY_SHORT = Pattern.compile(
            "(?<![\\u05D0-\\u05EA])ו?ב(ראשון|שני|שלישי|רביעי|חמישי|שישי|שבת)(?![\\u05D0-\\u05EA])");

    private static final Pattern ENGLISH_DAY = Pattern.compile(
            "\\b(sunday|monday|tuesday|wednesday|thursday|friday|saturday)\\b");

    // A Hebrew word that starts with ב (or וב): "בכלכלה" → group 1 is "כלכלה".
    private static final Pattern HEBREW_B_WORD =
            Pattern.compile("(?<![\\u05D0-\\u05EA])ו?ב([\\u05D0-\\u05EA]{2,})");

    // "in economics", "for the history ..." → group 1 is the word after it.
    private static final Pattern ENGLISH_IN_FOR =
            Pattern.compile("\\b(?:in|for)\\s+(?:the\\s+|my\\s+)?([a-z]+)");

    /**
     * Reads one line. Returns null when there is no exam, project or grade word in it.
     *
     * @param text  what the student typed
     * @param today today's date as "yyyy-MM-dd" (a parameter, so tests can pick the day)
     */
    public static Result parse(String text, String today) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        String lower = normalize(text).toLowerCase(Locale.ROOT);
        boolean hebrew = containsHebrew(lower);

        // 1. A written date, cut out of the text so "12/1" is not read as the grade 12.
        int day = 0;
        int month = 0;
        String yearText = null;
        boolean hasNumericDate = false;
        String withoutDate = lower;
        Matcher dateMatcher = NUMERIC_DATE.matcher(lower);
        while (dateMatcher.find()) {
            int d = Integer.parseInt(dateMatcher.group(1));
            int m = Integer.parseInt(dateMatcher.group(2));
            if (d >= 1 && d <= 31 && m >= 1 && m <= 12) {
                day = d;
                month = m;
                yearText = dateMatcher.group(3); // null when there is no year
                hasNumericDate = true;
                withoutDate = lower.substring(0, dateMatcher.start()) + " "
                        + lower.substring(dateMatcher.end());
                break;
            }
        }

        // 2. The type.
        int examAt = firstIndex(lower, EXAM_WORDS);
        int projectAt = firstIndex(lower, PROJECT_WORDS);
        int gradeAt = firstIndex(lower, GRADE_WORDS);
        double score = findScore(withoutDate);

        Result result = new Result();
        int keywordAt;
        if (gradeAt >= 0 && score >= 0) {
            result.type = TYPE_GRADE;
            result.score = score;
            keywordAt = gradeAt;
        } else if (examAt >= 0 && (projectAt < 0 || examAt < projectAt)) {
            result.type = TYPE_EXAM;
            keywordAt = examAt;
        } else if (projectAt >= 0) {
            result.type = TYPE_PROJECT;
            keywordAt = projectAt;
        } else {
            return null; // we can't tell what this is
        }
        boolean grade = TYPE_GRADE.equals(result.type);

        // 3. The date.
        if (hasNumericDate) {
            result.date = numericDate(day, month, yearText, today, grade);
        } else {
            result.date = wordDate(lower, today);
            if (result.date == null) {
                result.date = weekdayDate(lower, today, grade);
            }
        }
        if (result.date == null && grade) {
            result.date = today; // "I got 90" means a grade you got today
        }

        // 4. The subject.
        result.subject = knownSubject(lower, hebrew);
        if (result.subject.isEmpty()) {
            result.subject = hebrew ? hebrewSubjectAfter(lower, keywordAt)
                    : englishSubjectAfterInFor(lower);
        }

        result.title = text.trim();
        return result;
    }

    // ---------- Dates ----------

    /** 12/1 → a date. With no year: this year, or next year if it already passed (grades: last year if it is still to come). */
    private static String numericDate(int day, int month, String yearText, String today, boolean grade) {
        int thisYear = Integer.parseInt(today.substring(0, 4));
        if (yearText != null) {
            int year = Integer.parseInt(yearText);
            if (yearText.length() == 2) {
                year = 2000 + year; // "27" → 2027
            }
            return makeDate(year, month, day);
        }
        String date = makeDate(thisYear, month, day);
        if (date == null) {
            return null;
        }
        // "yyyy-MM-dd" text sorts like dates, so compareTo tells which day comes first.
        if (!grade && date.compareTo(today) < 0) {
            return makeDate(thisYear + 1, month, day); // an exam on 12/1 asked in December is next January
        }
        if (grade && date.compareTo(today) > 0) {
            return makeDate(thisYear - 1, month, day); // a grade can't come from the future
        }
        return date;
    }

    /** "yyyy-MM-dd", or null for a day that does not exist (like 31/2). */
    private static String makeDate(int year, int month, int day) {
        String date = String.format(Locale.US, "%04d-%02d-%02d", year, month, day);
        return DateUtils.parse(date) == null ? null : date;
    }

    /** today / tomorrow / day after tomorrow / yesterday, in both languages. */
    private static String wordDate(String lower, String today) {
        if (findWord(lower, "מחרתיים") >= 0 || findWord(lower, "day after tomorrow") >= 0) {
            return DateUtils.addDays(today, 2);
        }
        if (findWord(lower, "מחר") >= 0 || findWord(lower, "tomorrow") >= 0) {
            return DateUtils.addDays(today, 1);
        }
        if (findWord(lower, "היום") >= 0 || findWord(lower, "today") >= 0) {
            return today;
        }
        if (findWord(lower, "אתמול") >= 0 || findWord(lower, "yesterday") >= 0) {
            return DateUtils.addDays(today, -1);
        }
        return null;
    }

    /**
     * "on tuesday", "ביום שלישי", "יום ג", "בשלישי".
     * For exams and projects: the NEXT such day (today's weekday means a week from today).
     * For grades: the LAST such day (today's weekday means today).
     */
    private static String weekdayDate(String lower, String today, boolean grade) {
        int target = 0; // 1 = Sunday ... 7 = Saturday, 0 = no day found
        Matcher m = HEBREW_DAY.matcher(lower);
        if (m.find()) {
            target = hebrewDayNumber(m.group(1));
        }
        if (target == 0) {
            m = HEBREW_DAY_SHORT.matcher(lower);
            if (m.find()) {
                target = hebrewDayNumber(m.group(1));
            }
        }
        if (target == 0) {
            m = ENGLISH_DAY.matcher(lower);
            if (m.find()) {
                target = indexOf(WEEKDAYS_EN, m.group(1)) + 1;
            }
        }
        if (target == 0) {
            return null;
        }
        int todayNumber = DateUtils.dayOfWeek(today);
        if (grade) {
            int back = (todayNumber - target + 7) % 7;
            return DateUtils.addDays(today, -back);
        }
        int ahead = (target - todayNumber + 7) % 7;
        if (ahead == 0) {
            ahead = 7;
        }
        return DateUtils.addDays(today, ahead);
    }

    /** "שלישי" or "ג" → 3 (Tuesday). */
    private static int hebrewDayNumber(String word) {
        if (word.length() == 1) {
            return WEEKDAY_LETTERS_HE.indexOf(word) + 1;
        }
        return indexOf(WEEKDAYS_HE, word) + 1;
    }

    // ---------- Grade ----------

    /** The first number from 0 to 100, or -1 if there is none. */
    private static double findScore(String text) {
        Matcher m = NUMBER.matcher(text);
        while (m.find()) {
            double value = Double.parseDouble(m.group());
            if (value >= 0 && value <= 100) {
                return value;
            }
        }
        return -1;
    }

    // ---------- Subject ----------

    /** The known subject that appears first in the text, in the text's language, or "". */
    private static String knownSubject(String lower, boolean hebrew) {
        String best = "";
        int bestAt = Integer.MAX_VALUE;
        for (String[] row : SUBJECTS) {
            for (int i = 2; i < row.length; i++) { // 0 and 1 are the display names
                int at = findWord(lower, row[i]);
                if (at >= 0 && at < bestAt) {
                    bestAt = at;
                    best = hebrew ? row[1] : row[0];
                }
            }
        }
        return best;
    }

    /** Hebrew: the first word starting with ב after the type word ("מבחן בכלכלה" → "כלכלה"). */
    private static String hebrewSubjectAfter(String lower, int keywordAt) {
        Matcher m = HEBREW_B_WORD.matcher(lower);
        m.region(keywordAt, lower.length());
        // Region bounds would hide the letter before the region from (?<!...), so turn that off.
        m.useTransparentBounds(true);
        while (m.find()) {
            String wholeWord = m.group();
            if (wholeWord.startsWith("ו")) {
                wholeWord = wholeWord.substring(1);
            }
            String word = m.group(1);
            if (indexOf(NOT_SUBJECTS_HE, wholeWord) < 0
                    && indexOf(WEEKDAYS_HE, word) < 0
                    && !isTypeWord(wholeWord)) {
                return word;
            }
        }
        return "";
    }

    /** English: the word after "in" or "for" ("midterm in economics" → "Economics"). */
    private static String englishSubjectAfterInFor(String lower) {
        Matcher m = ENGLISH_IN_FOR.matcher(lower);
        while (m.find()) {
            String word = m.group(1);
            if (indexOf(NOT_SUBJECTS_EN, word) < 0
                    && indexOf(WEEKDAYS_EN, word) < 0
                    && !isTypeWord(word)) {
                return Character.toUpperCase(word.charAt(0)) + word.substring(1);
            }
        }
        return "";
    }

    private static boolean isTypeWord(String word) {
        return firstIndex(word, EXAM_WORDS) >= 0
                || firstIndex(word, PROJECT_WORDS) >= 0
                || firstIndex(word, GRADE_WORDS) >= 0;
    }

    // ---------- Small text helpers ----------

    /** Hebrew keyboards have their own quote marks (״ and ׳); turn them into plain " and '. */
    private static String normalize(String text) {
        return text.replace('״', '"').replace('׳', '\'')
                .replace('“', '"').replace('”', '"')
                .replace('‘', '\'').replace('’', '\'');
    }

    private static boolean isHebrewLetter(char c) {
        return c >= 'א' && c <= 'ת';
    }

    private static boolean containsHebrew(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (isHebrewLetter(text.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    /** The smallest position where any of the words appears as a word, or -1. */
    private static int firstIndex(String text, String[] words) {
        int best = -1;
        for (String word : words) {
            int at = findWord(text, word);
            if (at >= 0 && (best < 0 || at < best)) {
                best = at;
            }
        }
        return best;
    }

    /**
     * Where the word appears as a whole word, or -1. "test" is not found inside "latest".
     * A Hebrew word may have prefix letters glued on: "מבחן" is found in "במבחן" and "למבחן".
     */
    static int findWord(String text, String word) {
        boolean hebrewWord = isHebrewLetter(word.charAt(0));
        int from = 0;
        while (true) {
            int at = text.indexOf(word, from);
            if (at < 0) {
                return -1;
            }
            int end = at + word.length();
            boolean endOk = end == text.length() || !Character.isLetter(text.charAt(end));

            // Walk back to the start of the word to see what is glued in front.
            int start = at;
            while (start > 0 && Character.isLetter(text.charAt(start - 1))) {
                start--;
            }
            String prefix = text.substring(start, at);
            boolean startOk = prefix.isEmpty()
                    || (hebrewWord && indexOf(HEBREW_PREFIXES, prefix) >= 0);

            if (endOk && startOk) {
                return at;
            }
            from = at + 1;
        }
    }

    /** Position of a value in an array, or -1. */
    private static int indexOf(String[] array, String value) {
        for (int i = 0; i < array.length; i++) {
            if (array[i].equals(value)) {
                return i;
            }
        }
        return -1;
    }
}
