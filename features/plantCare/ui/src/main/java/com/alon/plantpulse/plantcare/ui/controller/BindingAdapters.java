package com.alon.plantpulse.plantcare.ui.controller;

import android.content.Context;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;

import androidx.annotation.Nullable;
import androidx.databinding.BindingAdapter;

import com.alon.plantpulse.plantcare.ui.R;
import com.alon.plantpulse.plantcare.ui.model.FixedRecurrenceInterval;
import com.alon.plantpulse.plantcare.ui.model.RecurrenceType;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;

/**
 * Java implementation of Data Binding adapters for the Plant Care feature.
 * Methods are public static to be recognized by the Data Binding compiler.
 */
public class BindingAdapters {

    @BindingAdapter("setReminderMessage")
    public static void setReminderMessage(TextInputEditText view, @Nullable String message) {
        if (message == null) return;

        String currentText = view.getText() != null ? view.getText().toString() : "";

        // Only update the view if the state contains a different value
        if (!currentText.equals(message)) {
            view.setText(message);

            // Move cursor to the end of the text
            view.setSelection(message.length());
        }
    }

    @BindingAdapter("setReminderDate")
    public static void setReminderDate(MaterialButton view, LocalDate date) {
        if (date == null) return;

        Context context = view.getContext();

        // Retrieve the pattern from strings.xml: "MMM dd, yyyy"
        String pattern = context.getString(R.string.date_format_pattern);

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern, Locale.getDefault());

        view.setText(date.format(formatter));
    }

    @BindingAdapter("setReminderTime")
    public static void setReminderTime(MaterialButton view, LocalTime time) {
        if (time == null) return;

        Context context = view.getContext();

        // Retrieve the pattern from strings.xml: "HH:mm"
        String pattern = context.getString(R.string.time_format_pattern);

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern, Locale.getDefault());

        view.setText(time.format(formatter));
    }

    @BindingAdapter("setWateringFrequency")
    public static void setWateringFrequency(MaterialButtonToggleGroup view, RecurrenceType type) {
        if (type == null) {
            return;
        }

        int targetId;
        switch (type) {
            case NONE:
                targetId = R.id.btn_type_none;
                break;
            case ROUTINE:
                targetId = R.id.btn_type_routine;
                break;
            case INTERVAL:
                targetId = R.id.btn_type_interval;
                break;
            default:
                targetId = android.view.View.NO_ID;
                break;
        }

        // Prevent infinite loops by checking if the selection actually changed
        if (view.getCheckedButtonId() != targetId) {
            view.check(targetId);
        }
    }

    @BindingAdapter("setWeeklyRoutine")
    public static void setWeeklyRoutine(ChipGroup view, Set<DayOfWeek> days) {
        // Iterate through all children in the ChipGroup
        for (int i = 0; i < view.getChildCount(); i++) {
            View child = view.getChildAt(i);

            if (child instanceof Chip) {
                Chip chip = (Chip) child;

                // java.time.DayOfWeek is 1-indexed (1 = Monday, 7 = Sunday).
                // This logic assumes chips are added to the XML in order (Index 0 = Monday).
                DayOfWeek day = DayOfWeek.of(i + 1);

                boolean shouldBeChecked = (days != null && days.contains(day));

                // Only update if the view state differs from the domain state
                // to prevent infinite loops during data binding.
                if (chip.isChecked() != shouldBeChecked) {
                    chip.setChecked(shouldBeChecked);
                }
            }
        }
    }

    @BindingAdapter("setFixedInterval")
    public static void setFixedInterval(AutoCompleteTextView view, FixedRecurrenceInterval interval) {
        Context context = view.getContext();
        String everyWeek = context.getString(R.string.recurrence_every_week);
        String everyTwoWeeks = context.getString(R.string.recurrence_every_two_weeks);
        String everyThreeWeeks = context.getString(R.string.recurrence_every_three_weeks);
        String selectedText;

        // 1. Initialize the adapter if it's not already set
        if (view.getAdapter() == null) {
            String[] items = {
                    context.getString(R.string.recurrence_every_week),
                    context.getString(R.string.recurrence_every_two_weeks),
                    context.getString(R.string.recurrence_every_three_weeks)
            };

            // Using the standard Material 3 list item layout
            ArrayAdapter<String> adapter = new ArrayAdapter<>(
                    context,
                    android.R.layout.simple_dropdown_item_1line,
                    items
            );
            view.setAdapter(adapter);
        }


        if (interval == null) return;

        switch (interval) {
            case EVERY_TWO_WEEKS:
                selectedText = everyTwoWeeks;
                break;
            case EVERY_THREE_WEEKS:
                selectedText = everyThreeWeeks;
                break;
            case EVERY_WEEK:
            default:
                selectedText = everyWeek;
                break;
        }

        // Update only if needed to prevent infinite loops in two-way scenarios
        if (!view.getText().toString().equals(selectedText)) {
            view.setText(selectedText, false);
        }
    }
}
