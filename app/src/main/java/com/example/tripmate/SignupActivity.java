package com.example.tripmate;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class SignupActivity extends AppCompatActivity {

    TextInputLayout tilUser, tilPass;
    TextInputEditText etUser, etPass;
    MaterialButton btnSignup;
    TextView ruleLen, ruleUpper, ruleLower, ruleDigit, ruleSpecial;
    DBHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        tilUser = findViewById(R.id.tilUser);
        tilPass = findViewById(R.id.tilPass);
        etUser = findViewById(R.id.etUser);
        etPass = findViewById(R.id.etPass);
        btnSignup = findViewById(R.id.btnSignup);
        ruleLen = findViewById(R.id.ruleLen);
        ruleUpper = findViewById(R.id.ruleUpper);
        ruleLower = findViewById(R.id.ruleLower);
        ruleDigit = findViewById(R.id.ruleDigit);
        ruleSpecial = findViewById(R.id.ruleSpecial);
        db = new DBHelper(this);

        PasswordToggle.attach(tilPass, etPass);          // eye icon: show / hide password

        // Live checklist of the password rules
        etPass.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                tilPass.setError(null);
                updateRules(s.toString());
            }
        });
        updateRules("");

        btnSignup.setOnClickListener(v -> attemptSignup());
        etPass.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptSignup();
                return true;
            }
            return false;
        });

        findViewById(R.id.tvGoLogin).setOnClickListener(v -> finish());
    }

    private void attemptSignup() {
        String user = etUser.getText() == null ? "" : etUser.getText().toString().trim();
        String pass = etPass.getText() == null ? "" : etPass.getText().toString();

        tilUser.setError(null);
        tilPass.setError(null);

        if (user.isEmpty()) {
            tilUser.setError("Enter a username");
            return;
        }
        String problem = validatePassword(pass);
        if (problem != null) {
            tilPass.setError(problem);
            return;
        }

        if (db.registerUser(user, pass)) {
            Toast.makeText(this, "Account created. Please sign in.", Toast.LENGTH_SHORT).show();

            // Bundle to pass the username to the Login activity (Experiment 5)
            Intent i = new Intent(this, LoginActivity.class);
            Bundle extras = new Bundle();
            extras.putString("username", user);
            i.putExtras(extras);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
            finish();
        } else {
            tilUser.setError("Username already exists");
        }
    }

    // Password rules from Experiment 5
    private String validatePassword(String p) {
        if (p.length() < 8) return "Use at least 8 characters";
        if (!p.matches(".*[A-Z].*")) return "Add an uppercase letter";
        if (!p.matches(".*[a-z].*")) return "Add a lowercase letter";
        if (!p.matches(".*[0-9].*")) return "Add a number";
        if (!p.matches(".*[^A-Za-z0-9].*")) return "Add a special character";
        return null;
    }

    private void updateRules(String p) {
        setRule(ruleLen, p.length() >= 8);
        setRule(ruleUpper, p.matches(".*[A-Z].*"));
        setRule(ruleLower, p.matches(".*[a-z].*"));
        setRule(ruleDigit, p.matches(".*[0-9].*"));
        setRule(ruleSpecial, p.matches(".*[^A-Za-z0-9].*"));
    }

    private void setRule(TextView row, boolean met) {
        int icon = met ? R.drawable.ic_rule_on : R.drawable.ic_rule_off;
        int color = ContextCompat.getColor(this, met ? R.color.tm_success : R.color.tm_text_secondary);
        row.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0);
        row.setTextColor(color);
    }
}