
package com.mamun.ayna;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;

public class ProfileActivity extends Activity {

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private LinearLayout profileContainer;
    private TextView nameView;
    private TextView emailView;
    private TextView phoneView;
    private TextView countryView;
    private TextView dobView;
    private TextView statusView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "আগে Login করুন", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        buildScreen();
        loadProfile();
    }

    private void buildScreen() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(Color.rgb(245, 247, 251));

        profileContainer = new LinearLayout(this);
        profileContainer.setOrientation(LinearLayout.VERTICAL);
        profileContainer.setPadding(20, 24, 20, 24);

        TextView heading = new TextView(this);
        heading.setText("AYNA My Profile");
        heading.setTextSize(25);
        heading.setTextColor(Color.rgb(23, 105, 170));
        heading.setTypeface(null, Typeface.BOLD);
        heading.setGravity(Gravity.CENTER);
        heading.setPadding(0, 10, 0, 25);
        profileContainer.addView(heading);

        nameView = createInfoView();
        emailView = createInfoView();
        phoneView = createInfoView();
        countryView = createInfoView();
        dobView = createInfoView();

        profileContainer.addView(nameView);
        profileContainer.addView(emailView);
        profileContainer.addView(phoneView);
        profileContainer.addView(countryView);
        profileContainer.addView(dobView);

        statusView = createInfoView();
        statusView.setGravity(Gravity.CENTER);
        profileContainer.addView(statusView);

        Button refreshButton = new Button(this);
        refreshButton.setText("Refresh Profile");
        profileContainer.addView(refreshButton);

        refreshButton.setOnClickListener(v -> loadProfile());

        Button logoutButton = new Button(this);
        logoutButton.setText("Logout");
        logoutButton.setTextColor(Color.WHITE);
        logoutButton.setBackgroundColor(Color.rgb(190, 45, 45));
        profileContainer.addView(logoutButton);

        logoutButton.setOnClickListener(v -> logout());

        scrollView.addView(profileContainer);
        setContentView(scrollView);
    }

    private TextView createInfoView() {
        TextView view = new TextView(this);
        view.setTextSize(16);
        view.setTextColor(Color.BLACK);
        view.setPadding(14, 16, 14, 16);
        view.setBackgroundColor(Color.WHITE);

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );

        params.setMargins(0, 0, 0, 12);
        view.setLayoutParams(params);

        return view;
    }

    private void loadProfile() {
        FirebaseUser currentUser = auth.getCurrentUser();

        if (currentUser == null) {
            return;
        }

        statusView.setText("Profile loading...");

        String uid = currentUser.getUid();

        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener(document -> {

                if (!document.exists()) {
                    showAuthInfo(currentUser);
                    statusView.setText(
                        "Firestore-এ Profile তথ্য পাওয়া যায়নি"
                    );
                    return;
                }

                displayProfile(document, currentUser);
                statusView.setText("Profile loaded successfully");

            })
            .addOnFailureListener(error -> {
                showAuthInfo(currentUser);
                statusView.setText(
                    "Profile load failed: " + error.getMessage()
                );
            });
    }

    private void displayProfile(
        DocumentSnapshot document,
        FirebaseUser currentUser
    ) {
        String name = getValue(document, "name");
        String email = getValue(document, "email");
        String phone = getValue(document, "phone");
        String country = getValue(document, "country");
        String dob = getValue(document, "dateOfBirth");
        if (dob.isEmpty()) {
            dob = getValue(document, "dob");
        }

        if (email.isEmpty() && currentUser.getEmail() != null) {
            email = currentUser.getEmail();
        }

        if (phone.isEmpty() && currentUser.getPhoneNumber() != null) {
            phone = currentUser.getPhoneNumber();
        }

        nameView.setText("Name: " + showValue(name));
        emailView.setText("Email: " + showValue(email));
        phoneView.setText("Phone: " + showValue(phone));
        countryView.setText("Country: " + showValue(country));
        dobView.setText("Date of Birth: " + showValue(dob));
    }

    private void showAuthInfo(FirebaseUser currentUser) {
        String email = currentUser.getEmail() == null
            ? "" : currentUser.getEmail();

        String phone = currentUser.getPhoneNumber() == null
            ? "" : currentUser.getPhoneNumber();

        nameView.setText("Name: AYNA User");
        emailView.setText("Email: " + showValue(email));
        phoneView.setText("Phone: " + showValue(phone));
        countryView.setText("Country: Not available");
        dobView.setText("Date of Birth: Not available");
    }

    private String getValue(
        DocumentSnapshot document,
        String field
    ) {
        Object value = document.get(field);
        return value == null ? "" : String.valueOf(value);
    }

    private String showValue(String value) {
        return value == null || value.trim().isEmpty()
            ? "Not available" : value;
    }

    private void logout() {
        auth.signOut();

        Intent intent = new Intent(
            ProfileActivity.this,
            LoginActivity.class
        );

        intent.setFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK
            | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}
