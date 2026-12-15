
package com.mamun.ayna.transactions;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.widget.*;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.Locale;

public class TransactionHistoryActivity extends Activity {

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private LinearLayout layout;
    private TextView statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        ScrollView scroll = new ScrollView(this);

        layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(25, 25, 25, 25);
        layout.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);
        title.setText("AYNA Transaction History");
        title.setTextSize(23);
        layout.addView(title);

        statusText = new TextView(this);
        statusText.setText("লেনদেন লোড হচ্ছে...");
        layout.addView(statusText);

        scroll.addView(layout);
        setContentView(scroll);

        loadTransactions();
    }

    private void loadTransactions() {
        if (auth.getCurrentUser() == null) {
            statusText.setText("প্রথমে Login করুন");
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        db.collection("payoutRequests")
                .whereEqualTo("creatorId", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snapshot -> {

                    layout.removeViews(
                            2, layout.getChildCount() - 2
                    );

                    statusText.setText(
                            "মোট অনুরোধ: " + snapshot.size()
                    );

                    if (snapshot.isEmpty()) {
                        addText("এখনো কোনো লেনদেন নেই।");
                        return;
                    }

                    for (QueryDocumentSnapshot doc : snapshot) {
                        String method = doc.getString("method");
                        String status = doc.getString("status");
                        Number amount = doc.getDouble("amount");

                        String amountText = amount == null
                                ? "0.00"
                                : String.format(
                                        Locale.US,
                                        "%.2f",
                                        amount.doubleValue()
                                );

                        addText(
                                "Method: " + method +
                                "\nAmount: ৳ " + amountText +
                                "\nStatus: " + status
                        );
                    }
                })
                .addOnFailureListener(e ->
                        statusText.setText(
                                "লোড ব্যর্থ: " + e.getMessage()
                        )
                );
    }

    private void addText(String message) {
        TextView item = new TextView(this);
        item.setText(message);
        item.setTextSize(16);
        item.setTextColor(Color.DKGRAY);
        item.setPadding(15, 20, 15, 20);
        item.setBackgroundColor(Color.rgb(245, 247, 250));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(0, 10, 0, 10);
        layout.addView(item, params);
    }
}
