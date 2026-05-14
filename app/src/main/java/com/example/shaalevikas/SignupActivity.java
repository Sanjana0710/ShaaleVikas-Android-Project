package com.example.shaalevikas;

import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class SignupActivity extends AppCompatActivity {
    private EditText nameInput;
    private EditText emailInput;
    private EditText passwordInput;
    private EditText confirmPasswordInput;
    private RadioButton adminRoleButton;
    private Button signupButton;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean signupWaiting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        nameInput = findViewById(R.id.nameInput);
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        confirmPasswordInput = findViewById(R.id.confirmPasswordInput);
        adminRoleButton = findViewById(R.id.adminRoleButton);
        signupButton = findViewById(R.id.signupButton);
        Button loginLinkButton = findViewById(R.id.loginLinkButton);
        loginLinkButton.setOnClickListener(v -> finish());
        signupButton.setOnClickListener(v -> signup());
    }

    private void signup() {
        String name = nameInput.getText().toString().trim();
        String email = emailInput.getText().toString().trim().toLowerCase(Locale.US);
        String password = passwordInput.getText().toString();
        String confirm = confirmPasswordInput.getText().toString();
        String role = adminRoleButton.isChecked() ? "admin" : "user";
        emailInput.setText(email);

        if (name.length() < 2) {
            nameInput.setError("Enter your name");
            return;
        }
        if (!isValidGmail(email)) {
            emailInput.setError("Enter a valid @gmail.com address");
            return;
        }
        if (!isStrongPassword(password)) {
            passwordInput.setError("6+ chars, 1 capital, 1 number, 1 special");
            return;
        }
        if (!password.equals(confirm)) {
            confirmPasswordInput.setError("Passwords do not match");
            return;
        }
        if (!hasOnlineConnection()) {
            Toast.makeText(this, "Emulator has no internet. Fix Wi-Fi/network, then tap Sign up.", Toast.LENGTH_LONG).show();
            return;
        }

        signupWaiting = true;
        signupButton.setEnabled(false);
        signupButton.setText("Checking Firebase...");
        startSignupTimeout();
        FirebaseAuth.getInstance()
                .createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    signupWaiting = false;
                    saveProfileAndOpenDashboard(result.getUser().getUid(), name, email, role);
                })
                .addOnFailureListener(error -> {
                    signupWaiting = false;
                    signupButton.setEnabled(true);
                    signupButton.setText("Sign up");
                    if (error instanceof FirebaseAuthException
                            && "ERROR_EMAIL_ALREADY_IN_USE".equals(((FirebaseAuthException) error).getErrorCode())) {
                        Toast.makeText(this, "Account already exists. Trying login with this password.", Toast.LENGTH_LONG).show();
                        loginExistingAccount(email, password, name, role);
                        return;
                    }
                    Toast.makeText(this, signupErrorMessage(error), Toast.LENGTH_LONG).show();
                });
    }

    private boolean isValidGmail(String email) {
        return email.matches("^[a-z0-9._%+-]+@gmail\\.com$");
    }

    private boolean isStrongPassword(String password) {
        return password.matches("^(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{6,}$");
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

    private void loginExistingAccount(String email, String password, String name, String role) {
        signupWaiting = true;
        signupButton.setEnabled(false);
        signupButton.setText("Checking Firebase...");
        startSignupTimeout();
        FirebaseAuth.getInstance()
                .signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    signupWaiting = false;
                    saveProfileAndOpenDashboard(result.getUser().getUid(), name, email, role);
                })
                .addOnFailureListener(error -> {
                    signupWaiting = false;
                    signupButton.setEnabled(true);
                    signupButton.setText("Sign up");
                    Toast.makeText(this, "Account exists, but password did not match. Please use Login.", Toast.LENGTH_LONG).show();
                });
    }

    private void saveProfileAndOpenDashboard(String uid, String name, String email, String role) {
        getSharedPreferences("profile", MODE_PRIVATE)
                .edit()
                .putString("name", name)
                .putString("role", role)
                .putBoolean("offlineMode", false)
                .apply();

        Map<String, Object> user = new HashMap<>();
        user.put("uid", uid);
        user.put("name", name);
        user.put("email", email);
        user.put("role", role);
        user.put("updatedAt", FieldValue.serverTimestamp());

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .set(user)
                .addOnSuccessListener(done -> {
                    signupButton.setEnabled(true);
                    signupButton.setText("Sign up");
                    startActivity(new Intent(this, DashboardActivity.class));
                    finish();
                })
                .addOnFailureListener(error -> {
                    signupButton.setEnabled(true);
                    signupButton.setText("Sign up");
                    Toast.makeText(this, error.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void startSignupTimeout() {
        handler.postDelayed(() -> {
            if (signupWaiting && !signupButton.isEnabled()) {
                signupWaiting = false;
                signupButton.setEnabled(true);
                signupButton.setText("Sign up");
                Toast.makeText(this, "Firebase is still waiting. Check emulator internet, then tap Sign up again.", Toast.LENGTH_LONG).show();
            }
        }, 12000);
    }

    private String signupErrorMessage(Exception error) {
        if (error instanceof FirebaseAuthException
                && "ERROR_NETWORK_REQUEST_FAILED".equals(((FirebaseAuthException) error).getErrorCode())) {
            return "Network error. Check internet on the emulator and try again.";
        }
        String message = error.getMessage();
        return message == null || message.trim().isEmpty() ? "Signup failed. Please try again." : message;
    }
}
