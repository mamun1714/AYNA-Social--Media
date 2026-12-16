
package com.mamun.ayna.payout;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.widget.*;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class OwnerPayoutApprovalActivity extends Activity {

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private LinearLayout listLayout;
    private TextView statusText;
    private Button refreshButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);
        root.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);
        title.setText("AYNA Owner - Payout Approval");
        title.setTextSize(22);
        title.setTextColor(Color.BLACK);
        root.addView(title);

        statusText = new TextView(this);
        statusText.setPadding(0, 16, 0, 16);
        root.addView(statusText);

        refreshButton = new Button(this);
        refreshButton.setText("Refresh Requests");
        root.addView(refreshButton);

        ScrollView scroll = new ScrollView(this);
        listLayout = new LinearLayout(this);
        listLayout.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listLayout);

        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        setContentView(root);

        refreshButton.setOnClickListener(v -> verifyAdminAndLoad());
        verifyAdminAndLoad();
    }

    private void verifyAdminAndLoad() {
        if (auth.getCurrentUser() == null) {
            statusText.setText("প্রথমে Owner/Admin account দিয়ে Login করুন।");
            listLayout.removeAllViews();
            return;
        }

        refreshButton.setEnabled(false);
        statusText.setText("Admin অনুমতি যাচাই হচ্ছে...");

        String uid = auth.getCurrentUser().getUid();

        db.collection("users").document(uid).get()
                .addOnSuccessListener(userDoc -> {
                    Boolean admin = userDoc.getBoolean("admin");

                    if (!Boolean.TRUE.equals(admin)) {
                        statusText.setText(
                            "অনুমতি নেই: শুধু Admin/Owner অনুমোদন করতে পারবেন।");
                        listLayout.removeAllViews();
                        refreshButton.setEnabled(true);
                        return;
                    }

                    loadPendingRequests();
                })
                .addOnFailureListener(e -> {
                    statusText.setText("Admin যাচাই ব্যর্থ: " + e.getMessage());
                    refreshButton.setEnabled(true);
                });
    }

    private void loadPendingRequests() {
        statusText.setText("Pending আবেদন লোড হচ্ছে...");
        listLayout.removeAllViews();

        db.collection("payoutRequests")
                .whereEqualTo("status", "pending")
                .get()
                .addOnSuccessListener(snapshot -> {
                    refreshButton.setEnabled(true);
                    listLayout.removeAllViews();

                    if (snapshot.isEmpty()) {
                        statusText.setText("কোনো Pending payout request নেই।");
                        return;
                    }

                    statusText.setText("Pending আবেদন: " + snapshot.size());

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        addRequestCard(doc);
                    }
                })
                .addOnFailureListener(e -> {
                    refreshButton.setEnabled(true);
                    statusText.setText("আবেদন লোড হয়নি: " + e.getMessage());
                });
    }

    private void addRequestCard(DocumentSnapshot doc) {
        String bank = value(doc, "bankName");
        String holder = value(doc, "accountName");
        String account = value(doc, "accountNumber");
        String creator = value(doc, "creatorId");
        String method = value(doc, "method");

        Number amountValue = doc.getDouble("amount");
        double amount = amountValue == null ? 0 : amountValue.doubleValue();

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(18, 18, 18, 18);
        card.setBackgroundColor(0xFFF1F1F1);

        TextView details = new TextView(this);
        details.setText(
                "পদ্ধতি: " + method
                + "\nব্যাংক: " + bank
                + "\nঅ্যাকাউন্টধারী: " + holder
                + "\nঅ্যাকাউন্ট নম্বর: " + account
                + "\nপরিমাণ: ৳ " + String.format(Locale.US, "%.2f", amount)
                + "\nআবেদনকারী UID: " + creator
                + "\nRequest ID: " + doc.getId()
        );
        details.setTextColor(Color.BLACK);
        details.setTextSize(15);
        card.addView(details);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);

        Button approve = new Button(this);
        approve.setText("Approve");

        Button reject = new Button(this);
        reject.setText("Reject");

        actions.addView(approve, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        actions.addView(reject, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        card.addView(actions);
        listLayout.addView(card);

        approve.setOnClickListener(v ->
                updateRequest(doc.getId(), "approved", approve, reject));

        reject.setOnClickListener(v ->
                updateRequest(doc.getId(), "rejected", approve, reject));
    }

    private String value(DocumentSnapshot doc, String key) {
        Object value = doc.get(key);
        return value == null ? "-" : String.valueOf(value);
    }

    private void updateRequest(String requestId, String newStatus,
                               Button approve, Button reject) {
        approve.setEnabled(false);
        reject.setEnabled(false);

        String uid = auth.getCurrentUser().getUid();

        Map<String, Object> updates = new HashMap<>();
        updates.put("status", newStatus);
        updates.put("reviewedBy", uid);
        updates.put("reviewedAt", FieldValue.serverTimestamp());

        db.collection("payoutRequests").document(requestId)
                .update(updates)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this,
                            newStatus.equals("approved")
                            ? "Payout অনুমোদিত হয়েছে"
                            : "Payout বাতিল হয়েছে",
                            Toast.LENGTH_LONG).show();

                    loadPendingRequests();
                })
                .addOnFailureListener(e -> {
                    approve.setEnabled(true);
                    reject.setEnabled(true);

                    Toast.makeText(this,
                            "আপডেট ব্যর্থ: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }
}
