package com.example.shaalevikas;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;

import java.util.Locale;

public class LoginActivity extends AppCompatActivity {
    private EditText emailInput;
    private EditText passwordInput;
    private Button loginButton;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean loginWaiting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        loginButton = findViewById(R.id.loginButton);
        Button signupLinkButton = findViewById(R.id.signupLinkButton);
        Button forgotPasswordButton = findViewById(R.id.forgotPasswordButton);
        signupLinkButton.setOnClickListener(v -> startActivity(new Intent(this, SignupActivity.class)));
        loginButton.setOnClickListener(v -> login());
        forgotPasswordButton.setOnClickListener(v -> showForgotPasswordDialog());
    }

    private void login() {
        String email = emailInput.getText().toString().trim().toLowerCase(Locale.US);
        String password = passwordInput.getText().toString();
        emailInput.setText(email);

        if (!isValidGmail(email)) {
            emailInput.setError("Enter a valid @gmail.com address");
            return;
        }
        if (password.isEmpty()) {
            passwordInput.setError("Password required");
            return;
        }
        if (!hasOnlineConnection()) {
            Toast.makeText(this, "Emulator has no internet. Fix Wi-Fi/network, then tap Login.", Toast.LENGTH_LONG).show();
            return;
        }

        loginWaiting = true;
        loginButton.setEnabled(false);
        loginButton.setText("Checking Firebase...");
        handler.postDelayed(() -> {
            if (loginWaiting && !loginButton.isEnabled()) {
                loginWaiting = false;
                loginButton.setEnabled(true);
                loginButton.setText("Login");
                Toast.makeText(this, "Firebase is still waiting. Check emulator internet, then tap Login again.", Toast.LENGTH_LONG).show();
            }
        }, 12000);
        FirebaseAuth.getInstance()
                .signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    loginWaiting = false;
                    loginButton.setEnabled(true);
                    loginButton.setText("Login");
                    getSharedPreferences("profile", MODE_PRIVATE)
                            .edit()
                            .putBoolean("offlineMode", false)
                            .apply();
                    startActivity(new Intent(this, DashboardActivity.class));
                    finish();
                })
                .addOnFailureListener(error -> {
                    loginWaiting = false;
                    loginButton.setEnabled(true);
                    loginButton.setText("Login");
                    Toast.makeText(this, loginErrorMessage(error), Toast.LENGTH_LONG).show();
                });
    }

    private boolean isValidGmail(String email) {
        return email.matches("^[a-z0-9._%+-]+@gmail\\.com$");
    }

    private boolean hasOnlineConnection() {
        ConnectivityManager manager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (manager == null) {
            return false;
        }
        Network network = manager.getActiveNetwork();
        if (network == null) {
            return false;
        }
        NetworkCapabilities capabilities = manager.getNetworkCapabilities(network);
        return capabilities != null
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    private String loginErrorMessage(Exception error) {
        if (error instanceof FirebaseAuthException) {
            String code = ((FirebaseAuthException) error).getErrorCode();
            if ("ERROR_INVALID_CREDENTIAL".equals(code)
                    || "ERROR_WRONG_PASSWORD".equals(code)
                    || "ERROR_USER_NOT_FOUND".equals(code)) {
                return "Login failed. Check the Gmail and password, or create an account first.";
            }
            if ("ERROR_NETWORK_REQUEST_FAILED".equals(code)) {
                return "Network error. Check internet on the emulator and try again.";
            }
        }
        String message = error.getMessage();
        return message == null || message.trim().isEmpty() ? "Login failed. Please try again." : message;
    }

    private void showForgotPasswordDialog() {
        android.view.View view = getLayoutInflater().inflate(R.layout.dialog_forgot_password, null);
        EditText resetEmailInput = view.findViewById(R.id.resetEmailInput);
        resetEmailInput.setText(emailInput.getText().toString().trim());

        new AlertDialog.Builder(this)
                .setTitle("Forgot Password")
                .setView(view)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Send Link", (dialog, which) -> {
                    String email = resetEmailInput.getText().toString().trim().toLowerCase(Locale.US);
                    if (!isValidGmail(email)) {
                        Toast.makeText(this, "Enter a lowercase @gmail.com address", Toast.LENGTH_LONG).show();
                        return;
                    }
                    sendResetEmail(email);
                })
                .show();
    }

    private void sendResetEmail(String email) {
        FirebaseAuth.getInstance()
                .sendPasswordResetEmail(email)
                .addOnSuccessListener(done -> {
                    Toast.makeText(this, "Password reset email sent. Check Gmail.", Toast.LENGTH_LONG).show();
                    openMailApp();
                })
                .addOnFailureListener(error -> Toast.makeText(this, error.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void openMailApp() {
        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_APP_EMAIL);
        try {
            startActivity(intent);
        } catch (Exception error) {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://mail.google.com/")));
        }
    }
}
