package com.example.tripmate;

import android.content.Intent;
import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class LoginActivity extends AppCompatActivity {

    TextInputLayout tilUser, tilPass;
    TextInputEditText etUser, etPass;
    MaterialButton btnLogin;
    TextView tvAttempts;
    DBHelper db;
    int attempts = 0;          // only 2 attempts are allowed (Experiment 5)

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Already signed in: go straight to the home screen
        if (SessionManager.isLoggedIn(this)) {
            openHome(SessionManager.getUser(this));
            return;
        }

        setContentView(R.layout.activity_login);

        tilUser = findViewById(R.id.tilUser);
        tilPass = findViewById(R.id.tilPass);
        etUser = findViewById(R.id.etLUser);
        etPass = findViewById(R.id.etLPass);
        btnLogin = findViewById(R.id.btnLogin);
        tvAttempts = findViewById(R.id.tvAttempts);
        db = new DBHelper(this);

        // Read the Bundle sent from SignupActivity (if any)
        Bundle extras = getIntent().getExtras();
        if (extras != null) {
            String prefill = extras.getString("username", "");
            if (!prefill.isEmpty()) etUser.setText(prefill);
        }

        PasswordToggle.attach(tilPass, etPass);          // eye icon: show / hide password

        btnLogin.setOnClickListener(v -> attemptLogin());
        etPass.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });

        findViewById(R.id.tvGoSignup).setOnClickListener(v ->
                startActivity(new Intent(this, SignupActivity.class)));
    }

    private void attemptLogin() {
        String user = etUser.getText() == null ? "" : etUser.getText().toString().trim();
        String pass = etPass.getText() == null ? "" : etPass.getText().toString();

        tilUser.setError(null);
        tilPass.setError(null);
        if (user.isEmpty()) {
            tilUser.setError("Enter your username");
            return;
        }
        if (pass.isEmpty()) {
            tilPass.setError("Enter your password");
            return;
        }

        if (db.checkUser(user, pass)) {
            Toast.makeText(this, "Successful Login", Toast.LENGTH_SHORT).show();
            SessionManager.login(this, user);             // start the session
            openHome(user);
        } else {
            attempts++;
            if (attempts >= 2) {
                Toast.makeText(this, "Failed Login Attempts", Toast.LENGTH_LONG).show();
                btnLogin.setEnabled(false);
                tvAttempts.setText("Sign in is disabled after 2 failed attempts.");
            } else {
                Toast.makeText(this, "Login Failed", Toast.LENGTH_SHORT).show();
                tvAttempts.setText("Incorrect username or password. 1 attempt remaining.");
            }
        }
    }

    private void openHome(String user) {
        Intent i = new Intent(this, MainActivity.class);
        Bundle out = new Bundle();                         // Bundle (Experiment 5)
        out.putString("username", user);
        i.putExtras(out);
        // clear the back stack so Back never returns to the login screen
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}