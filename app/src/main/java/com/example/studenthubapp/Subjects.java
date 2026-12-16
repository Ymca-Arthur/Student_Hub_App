package com.example.studenthubapp;

import android.content.Context;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;

/**
 * Suggestions for the subject field. The student can still type any subject:
 * an AutoCompleteTextView only offers the list, it does not force it.
 */
public class Subjects {

    /** Fills an AutoCompleteTextView with the common bagrut subjects (res/values/arrays.xml). */
    public static void attachSuggestions(Context context, AutoCompleteTextView field) {
        String[] subjects = context.getResources().getStringArray(R.array.common_subjects);
        field.setAdapter(new ArrayAdapter<>(context,
                android.R.layout.simple_dropdown_item_1line, subjects));
        field.setThreshold(1); // start suggesting after one letter
    }
}
