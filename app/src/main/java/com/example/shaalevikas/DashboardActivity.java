package com.example.shaalevikas;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DashboardActivity extends AppCompatActivity implements NeedAdapter.NeedActionListener {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final List<Need> needs = new ArrayList<>();
    private final List<Need> donorEntries = new ArrayList<>();
    private RecyclerView needsRecycler;
    private Button addNeedButton;
    private TextView welcomeText;
    private TextView roleText;
    private TextView sectionTitleText;
    private Button needsTabButton;
    private Button impactTabButton;
    private Button hallTabButton;
    private NeedAdapter needAdapter;
    private boolean isAdmin = false;
    private int currentMode = NeedAdapter.MODE_NEEDS;
    private int adapterMode = -1;
    private String activeNeedId;
    private String activeImageField;
    private String activeNeedImageUrl;
    private String activeBeforeImageUrl;
    private String activeAfterImageUrl;
    private String activeNeedImageBase64;
    private String activeBeforeImageBase64;
    private String activeAfterImageBase64;
    private String activeDonationImageBase64;

    private final ActivityResultLauncher<String> imagePicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::uploadPickedImage);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);
        getSharedPreferences("profile", MODE_PRIVATE)
                .edit()
                .putBoolean("offlineMode", false)
                .apply();

        needsRecycler = findViewById(R.id.needsRecycler);
        addNeedButton = findViewById(R.id.addNeedButton);
        welcomeText = findViewById(R.id.welcomeText);
        roleText = findViewById(R.id.roleText);
        sectionTitleText = findViewById(R.id.sectionTitleText);
        needsTabButton = findViewById(R.id.needsTabButton);
        impactTabButton = findViewById(R.id.impactTabButton);
        hallTabButton = findViewById(R.id.hallTabButton);
        Button logoutButton = findViewById(R.id.logoutButton);

        needsRecycler.setLayoutManager(new LinearLayoutManager(this));
        needsRecycler.setHasFixedSize(false);
        needsRecycler.setNestedScrollingEnabled(true);
        needsRecycler.setItemViewCacheSize(6);
        addNeedButton.setOnClickListener(v -> showNeedDialog(null));
        needsTabButton.setOnClickListener(v -> switchSection(NeedAdapter.MODE_NEEDS));
        impactTabButton.setOnClickListener(v -> switchSection(NeedAdapter.MODE_IMPACT));
        hallTabButton.setOnClickListener(v -> switchSection(NeedAdapter.MODE_HALL));
        logoutButton.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });

        loadUserRole();
        listenNeeds();
        listenPledges();
    }

    private void loadUserRole() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        db.collection("users").document(user.getUid()).get()
                .addOnSuccessListener(snapshot -> {
                    String name = snapshot.getString("name");
                    String role = snapshot.getString("role");
                    String savedName = getSharedPreferences("profile", MODE_PRIVATE).getString("name", "");
                    String savedRole = getSharedPreferences("profile", MODE_PRIVATE).getString("role", "user");
                    if (savedName != null && !savedName.trim().isEmpty()
                            && !"Student".equalsIgnoreCase(savedName)
                            && !"User".equalsIgnoreCase(savedName)
                            && !"Friend".equalsIgnoreCase(savedName)) {
                        name = savedName;
                    } else if (name == null || name.trim().isEmpty()
                            || "Friend".equalsIgnoreCase(name)
                            || "User".equalsIgnoreCase(name)
                            || "Student".equalsIgnoreCase(name)) {
                        name = "Student";
                    }
                    if (role == null || role.trim().isEmpty()) {
                        role = savedRole == null || savedRole.trim().isEmpty() ? "user" : savedRole;
                    }
                    Map<String, Object> profileFix = new HashMap<>();
                    profileFix.put("uid", user.getUid());
                    profileFix.put("name", name);
                    profileFix.put("email", user.getEmail());
                    profileFix.put("role", role);
                    profileFix.put("lastLoginAt", FieldValue.serverTimestamp());
                    db.collection("users").document(user.getUid()).set(profileFix, SetOptions.merge());

                    isAdmin = "admin".equalsIgnoreCase(role);
                    welcomeText.setText("Welcome, " + name);
                    roleText.setVisibility(View.GONE);
                    addNeedButton.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
                    seedDefaultNeedsIfEmpty();
                    refreshAdapter();
                });
    }

    private void listenNeeds() {
        db.collection("needs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        Toast.makeText(this, error.getMessage(), Toast.LENGTH_LONG).show();
                        return;
                    }
                    needs.clear();
                    if (snapshots != null) {
                        for (DocumentSnapshot document : snapshots.getDocuments()) {
                            Need need = document.toObject(Need.class);
                            if (need != null) {
                                need.id = document.getId();
                                needs.add(need);
                            }
                        }
                    }
                    refreshAdapter();
                });
    }

    private void listenPledges() {
        db.collection("pledges")
                .orderBy("amount", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        return;
                    }
                    donorEntries.clear();
                    if (snapshots != null) {
                        for (DocumentSnapshot document : snapshots.getDocuments()) {
                            Need donor = new Need();
                            donor.id = document.getId();
                            donor.donors = document.getString("donorName");
                            Double amount = document.getDouble("amount");
                            donor.amountCollected = amount == null ? 0 : amount;
                            donorEntries.add(donor);
                        }
                    }
                    if (currentMode == NeedAdapter.MODE_HALL) {
                        refreshAdapter();
                    }
                });
    }

    private void seedDefaultNeedsIfEmpty() {
        db.collection("needs").limit(1).get().addOnSuccessListener(snapshot -> {
            if (!snapshot.isEmpty()) {
                return;
            }
            createSampleNeed(
                    "Toilet Repair",
                    "Repair broken toilet doors, taps, and water line so students have a clean facility.",
                    20000,
                    12000,
                    "Class of 2012, Ravi, Meena");
            createSampleNeed(
                    "Classroom Roof Leak",
                    "Fix leaking roof sheets before monsoon and repaint damaged classroom wall.",
                    35000,
                    15000,
                    "Old Students Association");
            createSampleNeed(
                    "Library Benches",
                    "Provide strong benches and tables for the school reading area.",
                    18000,
                    6000,
                    "Waiting for more supporters");
        });
    }

    private void createSampleNeed(String title, String description, double cost, double collected, String donors) {
        Map<String, Object> values = new HashMap<>();
        values.put("title", title);
        values.put("description", description);
        values.put("costEstimate", cost);
        values.put("amountCollected", collected);
        values.put("donors", donors);
        values.put("needImageUrl", "");
        values.put("beforeImageUrl", "");
        values.put("afterImageUrl", "");
        values.put("needImageBase64", "");
        values.put("beforeImageBase64", "");
        values.put("afterImageBase64", "");
        values.put("createdAt", FieldValue.serverTimestamp());
        db.collection("needs").add(values);
    }

    private void refreshAdapter() {
        List<Need> displayItems = currentMode == NeedAdapter.MODE_HALL ? donorEntries : needs;
        if (needAdapter == null || adapterMode != currentMode) {
            needAdapter = new NeedAdapter(displayItems, isAdmin, currentMode, this);
            needsRecycler.setAdapter(needAdapter);
            adapterMode = currentMode;
            return;
        }
        needAdapter.update(displayItems, isAdmin, currentMode);
    }

    private void switchSection(int mode) {
        currentMode = mode;
        if (mode == NeedAdapter.MODE_NEEDS) {
            sectionTitleText.setText("Active School Needs");
            addNeedButton.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
        } else if (mode == NeedAdapter.MODE_IMPACT) {
            sectionTitleText.setText("Impact Photos");
            addNeedButton.setVisibility(View.GONE);
        } else {
            sectionTitleText.setText("Donor Hall of Fame");
            addNeedButton.setVisibility(View.GONE);
        }
        refreshAdapter();
    }

    @Override
    public void onEditNeed(Need need) {
        showNeedDialog(need);
    }

    @Override
    public void onDeleteNeed(Need need) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Need")
                .setMessage("Do you want to delete this need?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) ->
                        db.collection("needs").document(need.id).delete()
                                .addOnSuccessListener(done -> Toast.makeText(this, "Need deleted", Toast.LENGTH_SHORT).show())
                                .addOnFailureListener(error -> Toast.makeText(this, error.getMessage(), Toast.LENGTH_LONG).show()))
                .show();
    }

    @Override
    public void onPledgeNeed(Need need) {
        showPledgeDialog(need);
    }

    @Override
    public void onUploadAfterPhoto(Need need) {
        activeNeedId = need.id;
        activeAfterImageBase64 = need.afterImageBase64;
        activeImageField = "afterImageUrl";
        imagePicker.launch("image/*");
    }

    private void showNeedDialog(Need need) {
        View view = getLayoutInflater().inflate(R.layout.dialog_need, null);
        EditText titleInput = view.findViewById(R.id.titleInput);
        EditText descriptionInput = view.findViewById(R.id.descriptionInput);
        EditText costInput = view.findViewById(R.id.costInput);
        Button pickBeforeImageButton = view.findViewById(R.id.pickBeforeImageButton);
        Button pickAfterImageButton = view.findViewById(R.id.pickAfterImageButton);

        activeNeedId = need == null ? db.collection("needs").document().getId() : need.id;
        activeNeedImageUrl = need == null ? "" : need.needImageUrl;
        activeBeforeImageUrl = need == null ? "" : need.beforeImageUrl;
        activeAfterImageUrl = need == null ? "" : need.afterImageUrl;
        activeNeedImageBase64 = need == null ? "" : need.needImageBase64;
        activeBeforeImageBase64 = need == null ? "" : need.beforeImageBase64;
        activeAfterImageBase64 = need == null ? "" : need.afterImageBase64;

        if (need != null) {
            titleInput.setText(need.title);
            descriptionInput.setText(need.description);
            costInput.setText(String.format(Locale.US, "%.0f", need.costEstimate));
        }

        pickBeforeImageButton.setOnClickListener(v -> pickImage("beforeImageUrl"));
        pickAfterImageButton.setOnClickListener(v -> pickImage("afterImageUrl"));

        new AlertDialog.Builder(this)
                .setTitle(need == null ? "Add Need" : "Edit Need")
                .setView(view)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> saveNeed(
                        titleInput.getText().toString().trim(),
                        descriptionInput.getText().toString().trim(),
                        costInput.getText().toString().trim(),
                        need == null ? "0" : String.format(Locale.US, "%.0f", need.amountCollected)))
                .show();
    }

    private void pickImage(String field) {
        activeImageField = field;
        imagePicker.launch("image/*");
    }

    private void uploadPickedImage(Uri uri) {
        if (uri == null || activeNeedId == null || activeImageField == null) {
            return;
        }

        try {
            String imageBase64 = compressImageToBase64(uri);
            if ("needImageUrl".equals(activeImageField)) {
                activeNeedImageBase64 = imageBase64;
            } else if ("beforeImageUrl".equals(activeImageField)) {
                activeBeforeImageBase64 = imageBase64;
            } else if ("afterImageUrl".equals(activeImageField)) {
                activeAfterImageBase64 = imageBase64;
                if (currentMode == NeedAdapter.MODE_IMPACT) {
                    db.collection("needs").document(activeNeedId)
                            .update("afterImageBase64", activeAfterImageBase64)
                            .addOnSuccessListener(done -> Toast.makeText(this, "New impact photo uploaded", Toast.LENGTH_SHORT).show());
                    return;
                }
            } else if ("donationImage".equals(activeImageField)) {
                activeDonationImageBase64 = imageBase64;
                saveDonationImage(needById(activeNeedId), false);
                return;
            }
            Toast.makeText(this, "Image selected. Press Save to update the dashboard.", Toast.LENGTH_SHORT).show();
        } catch (Exception error) {
            Toast.makeText(this, "Could not read image: " + error.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void saveNeed(String title, String description, String costText, String collectedText) {
        if (title.isEmpty() || description.isEmpty()) {
            Toast.makeText(this, "Title and description are required", Toast.LENGTH_SHORT).show();
            return;
        }

        double cost = parseAmount(costText);
        double collected = parseAmount(collectedText);
        if (cost <= 0) {
            Toast.makeText(this, "Cost estimate must be more than 0", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> values = new HashMap<>();
        values.put("id", activeNeedId);
        values.put("title", title);
        values.put("description", description);
        values.put("costEstimate", cost);
        values.put("amountCollected", collected);
        values.put("donors", "");
        values.put("needImageUrl", activeNeedImageUrl);
        values.put("beforeImageUrl", activeBeforeImageUrl);
        values.put("afterImageUrl", activeAfterImageUrl);
        values.put("needImageBase64", activeNeedImageBase64);
        values.put("beforeImageBase64", activeBeforeImageBase64);
        values.put("afterImageBase64", activeAfterImageBase64);
        values.put("updatedAt", FieldValue.serverTimestamp());
        if (!values.containsKey("createdAt")) {
            values.put("createdAt", FieldValue.serverTimestamp());
        }

        db.collection("needs").document(activeNeedId).set(values, SetOptions.merge())
                .addOnSuccessListener(done -> Toast.makeText(this, "Need saved", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(error -> Toast.makeText(this, error.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void showPledgeDialog(Need need) {
        View view = getLayoutInflater().inflate(R.layout.dialog_pledge, null);
        EditText donorNameInput = view.findViewById(R.id.donorNameInput);
        EditText headlineInput = view.findViewById(R.id.headlineInput);
        EditText requiredAmountInput = view.findViewById(R.id.requiredAmountInput);
        EditText amountInput = view.findViewById(R.id.amountInput);
        Button pickDonationImageButton = view.findViewById(R.id.pickDonationImageButton);
        activeNeedId = need.id;
        activeDonationImageBase64 = "";

        String savedName = getSharedPreferences("profile", MODE_PRIVATE).getString("name", "");
        donorNameInput.setText(savedName);
        double remaining = Math.max(0, need.costEstimate - need.amountCollected);
        requiredAmountInput.setText(String.format(Locale.US, "%.0f", remaining));
        pickDonationImageButton.setOnClickListener(v -> pickImage("donationImage"));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Pledge to Help")
                .setView(view)
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Save", null)
                .setPositiveButton("Submit", null)
                .show();

        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> saveDonationImage(need, true));
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> savePledge(
                need,
                donorNameInput.getText().toString().trim(),
                headlineInput.getText().toString().trim(),
                amountInput.getText().toString().trim(),
                dialog));
    }

    private Need needById(String needId) {
        if (needId == null) {
            return null;
        }
        for (Need need : needs) {
            if (needId.equals(need.id)) {
                return need;
            }
        }
        return null;
    }

    private void saveDonationImage(Need need, boolean showMissingImageMessage) {
        if (activeDonationImageBase64 == null || activeDonationImageBase64.trim().isEmpty()) {
            if (showMissingImageMessage) {
                Toast.makeText(this, "Please upload an image first", Toast.LENGTH_SHORT).show();
            }
            return;
        }
        if (need == null || need.id == null) {
            Toast.makeText(this, "Could not find this need. Try opening it again.", Toast.LENGTH_SHORT).show();
            return;
        }
        need.afterImageBase64 = activeDonationImageBase64;
        refreshAdapter();
        db.collection("needs").document(need.id)
                .update("afterImageBase64", activeDonationImageBase64)
                .addOnSuccessListener(done -> Toast.makeText(this, "Image saved to Impact", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(error -> Toast.makeText(this, error.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void savePledge(Need need, String donorName, String headline, String amountText, AlertDialog dialog) {
        if (donorName.isEmpty()) {
            Toast.makeText(this, "Name is required", Toast.LENGTH_SHORT).show();
            return;
        }
        double amount = parseAmount(amountText);
        if (amount <= 0) {
            Toast.makeText(this, "Enter amount more than 0", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> pledge = new HashMap<>();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        pledge.put("needId", need.id);
        pledge.put("needTitle", need.title);
        pledge.put("needDescription", need.description);
        pledge.put("donorName", donorName);
        pledge.put("donorUid", user == null ? "" : user.getUid());
        pledge.put("donorEmail", user == null ? "" : user.getEmail());
        pledge.put("headline", headline);
        pledge.put("amount", amount);
        pledge.put("donationImageBase64", activeDonationImageBase64);
        pledge.put("createdAt", FieldValue.serverTimestamp());

        Map<String, Object> needUpdates = new HashMap<>();
        needUpdates.put("amountCollected", FieldValue.increment(amount));
        needUpdates.put("donors", appendDonor(need.donors, donorName));
        needUpdates.put("updatedAt", FieldValue.serverTimestamp());
        if (activeDonationImageBase64 != null && !activeDonationImageBase64.trim().isEmpty()) {
            needUpdates.put("afterImageBase64", activeDonationImageBase64);
        }

        db.collection("pledges").add(pledge)
                .addOnSuccessListener(done -> db.collection("needs").document(need.id)
                        .update(needUpdates)
                        .addOnSuccessListener(updated -> {
                            activeDonationImageBase64 = "";
                            Toast.makeText(this, "Pledge submitted", Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                        }))
                .addOnFailureListener(error -> Toast.makeText(this, error.getMessage(), Toast.LENGTH_LONG).show());
    }

    private String appendDonor(String donors, String donorName) {
        if (donors == null || donors.trim().isEmpty() || "Waiting for more supporters".equalsIgnoreCase(donors.trim())) {
            return donorName;
        }
        if (donors.toLowerCase(Locale.US).contains(donorName.toLowerCase(Locale.US))) {
            return donors;
        }
        return donors + ", " + donorName;
    }

    private double parseAmount(String text) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException error) {
            return 0;
        }
    }

    private String compressImageToBase64(Uri uri) throws Exception {
        InputStream inputStream = getContentResolver().openInputStream(uri);
        Bitmap original = BitmapFactory.decodeStream(inputStream);
        if (original == null) {
            throw new IllegalArgumentException("Invalid image");
        }

        int maxSize = 320;
        int width = original.getWidth();
        int height = original.getHeight();
        float ratio = Math.min((float) maxSize / width, (float) maxSize / height);
        if (ratio < 1) {
            width = Math.round(width * ratio);
            height = Math.round(height * ratio);
            original = Bitmap.createScaledBitmap(original, width, height, true);
        }

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        original.compress(Bitmap.CompressFormat.JPEG, 25, outputStream);
        return Base64.encodeToString(outputStream.toByteArray(), Base64.DEFAULT);
    }
}
