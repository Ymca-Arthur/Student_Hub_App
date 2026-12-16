package com.example.studenthubapp;

/**
 * The frameworks a student studies in (school, academic course, external class).
 * Projects, exams, lessons and grades are all tagged with one. The values are saved in Firestore,
 * so they must not change.
 */
public class Frameworks {

    public static final String SCHOOL = Project.FRAMEWORK_SCHOOL;
    public static final String COURSE = Project.FRAMEWORK_COURSE;
    public static final String EXTERNAL = Project.FRAMEWORK_EXTERNAL;

    /** The string resource the user sees for a saved value. Unknown values show as School. */
    public static int nameRes(String framework) {
        if (COURSE.equals(framework)) {
            return R.string.framework_course;
        }
        if (EXTERNAL.equals(framework)) {
            return R.string.framework_external;
        }
        return R.string.framework_school;
    }

    /** Which radio button to check for a saved value (layout: include_framework_group.xml). */
    public static int radioId(String framework) {
        if (COURSE.equals(framework)) {
            return R.id.courseRadio;
        }
        if (EXTERNAL.equals(framework)) {
            return R.id.externalRadio;
        }
        return R.id.schoolRadio;
    }

    /** The saved value for the checked radio button. */
    public static String fromRadioId(int checkedId) {
        if (checkedId == R.id.courseRadio) {
            return COURSE;
        }
        if (checkedId == R.id.externalRadio) {
            return EXTERNAL;
        }
        return SCHOOL;
    }
}
