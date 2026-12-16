package com.kush.ecosphere.ui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.kush.ecosphere.MainActivity;
import com.kush.ecosphere.R;
import com.kush.ecosphere.data.BillPreferences;

/**
 * WattFlow Login & Sign-Up screen.
 */
public class LoginActivity extends AppCompatActivity {

    private static final String AUTH_PREFS = "wattflow_auth";
    private static final String KEY_SAVED_EMAIL = "saved_email";

    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private MaterialButton btnLogin;
    private TextView tvWelcomeSubtitle;
    private TextView tvAuthPrompt;
    private TextView tvToggleAuthMode;

    private boolean isSignUpMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        BillPreferences.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_login);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.loginRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvWelcomeSubtitle = findViewById(R.id.tvWelcomeSubtitle);
        tvAuthPrompt = findViewById(R.id.tvAuthPrompt);
        tvToggleAuthMode = findViewById(R.id.tvToggleAuthMode);

        SharedPreferences authPrefs = getSharedPreferences(AUTH_PREFS, MODE_PRIVATE);
        String savedEmail = authPrefs.getString(KEY_SAVED_EMAIL, "");
        if (!savedEmail.isEmpty()) {
            etEmail.setText(savedEmail);
        }

        btnLogin.setOnClickListener(v -> handleAuthSubmit(authPrefs));

        findViewById(R.id.btnGuestContinue).setOnClickListener(v -> navigateToHome());

        tvToggleAuthMode.setOnClickListener(v -> {
            isSignUpMode = !isSignUpMode;
            if (isSignUpMode) {
                tvWelcomeSubtitle.setText("Create Your Account");
                btnLogin.setText("Sign Up");
                tvAuthPrompt.setText("Already have an account? ");
                tvToggleAuthMode.setText("Login");
            } else {
                tvWelcomeSubtitle.setText("Welcome Back!");
                btnLogin.setText("Login");
                tvAuthPrompt.setText("Don't have an account? ");
                tvToggleAuthMode.setText("Sign Up");
            }
            tilEmail.setError(null);
            tilPassword.setError(null);
        });
    }

    private void handleAuthSubmit(SharedPreferences authPrefs) {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Enter a valid email address");
            return;
        }
        tilEmail.setError(null);

        if (password.length() < 4) {
            tilPassword.setError("Password must be at least 4 characters");
            return;
        }
        tilPassword.setError(null);

        authPrefs.edit().putString(KEY_SAVED_EMAIL, email).apply();
        Toast.makeText(
                this,
                isSignUpMode ? "Account created! Welcome to WattFlow" : "Welcome back to WattFlow!",
                Toast.LENGTH_SHORT
        ).show();
        navigateToHome();
    }

    private void navigateToHome() {
        startActivity(new Intent(LoginActivity.this, MainActivity.class));
        finish();
    }
}
