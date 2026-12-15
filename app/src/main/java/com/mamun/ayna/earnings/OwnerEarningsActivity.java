
package com.mamun.ayna.earnings;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.widget.*;
import android.view.Gravity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.Locale;

public class OwnerEarningsActivity extends Activity {

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private LinearLayout layout;
    private TextView totalText, statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(25, 25, 25, 25);
        layout.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);
        title.setText("AYNA Owner Earnings");
        title.setTextSize(25);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        totalText = new TextView(this);
        totalText.setText("Owner Total Earnings: ৳ 0.00");
        totalText.setTextSize(20);
        totalText.setPadding(0, 30, 0, 20);
        layout.addView(totalText);

        statusText = new TextView(this);
        statusText.setText("আয়ের তথ্য লোড হচ্ছে...");
        layout.addView(statusText);

        Button refresh = new Button(this);
        refresh.setText("Refresh Earnings");
        layout.addView(refresh);
        refresh.setOnClickListener(v -> loadEarnings());

        setContentView(layout);
        loadEarnings();
    }

    private void loadEarnings() {
        if (auth.getCurrentUser() == null) {
            statusText.setText("প্রথমে Login করুন");
            return;
        }

        String uid = auth.getCurrentUser().getUid();
        statusText.setText("তথ্য লোড হচ্ছে...");

        db.collection("platformRevenue")
                .whereEqualTo("ownerId", uid)
                .get()
                .addOnSuccessListener(snapshot -> {

                    double total = 0;

                    for (QueryDocumentSnapshot doc :
                            snapshot) {

                        Number share = doc.getDouble("ownerShare");

                        if (share != null) {
                            total += share.doubleValue();
                        }
                    }

                    totalText.setText(String.format(
                            Locale.US,
                            "Owner Total Earnings: ৳ %.2f",
                            total
                    ));

                    statusText.setText(
                            "মোট Revenue Records: " + snapshot.size()
                    );
                })
                .addOnFailureListener(e ->
                        statusText.setText(
                                "তথ্য পাওয়া যায়নি: " + e.getMessage()
                        )
                );
    }
}
