package com.example.tripmate;

import android.graphics.Typeface;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Adds a show / hide eye icon to a password field. Used on Login and Sign Up. */
public final class PasswordToggle {

    private PasswordToggle() { }

    public static void attach(final TextInputLayout layout, final TextInputEditText field) {
        final boolean[] visible = {false};
        apply(layout, field, false);                       // hidden by default
        layout.setEndIconOnClickListener(v -> {
            visible[0] = !visible[0];
            apply(layout, field, visible[0]);
        });
    }

    private static void apply(TextInputLayout layout, TextInputEditText field, boolean visible) {
        int start = field.getSelectionStart();
        int end = field.getSelectionEnd();

        field.setTransformationMethod(visible
                ? HideReturnsTransformationMethod.getInstance()
                : PasswordTransformationMethod.getInstance());
        field.setTypeface(Typeface.DEFAULT);

        layout.setEndIconDrawable(visible ? R.drawable.ic_eye_off : R.drawable.ic_eye);
        layout.setEndIconContentDescription(visible ? "Hide password" : "Show password");

        // keep the cursor where the user was typing
        int length = field.getText() == null ? 0 : field.getText().length();
        if (start >= 0 && end >= 0 && start <= length && end <= length) {
            field.setSelection(start, end);
        }
    }
}