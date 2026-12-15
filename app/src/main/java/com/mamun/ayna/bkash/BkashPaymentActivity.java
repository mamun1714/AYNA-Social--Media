
package com.mamun.ayna.bkash;

import android.app.Activity;
import android.os.Bundle;
import android.widget.*;
import android.view.View;
import android.graphics.Color;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;

import java.util.HashMap;
import java.util.Map;

public class BkashPaymentActivity extends Activity {

    private EditText phoneInput, amountInput;
    private Button submitButton;
    private FirebaseFirestore db;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(30, 30, 30, 30);
        layout.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);
        title.setText("AYNA Owner - bKash Payout");
        title.setTextSize(22);
        layout.addView(title);

        phoneInput = new EditText(this);
        phoneInput.setHint("bKash Number");
        phoneInput.setInputType(3);
        layout.addView(phoneInput);

        amountInput = new EditText(this);
        amountInput.setHint("Amount (BDT)");
        amountInput.setInputType(8194);
        layout.addView(amountInput);

        submitButton = new Button(this);
        submitButton.setText("Submit bKash Request");
        layout.addView(submitButton);

        submitButton.setOnClickListener(v -> submitRequest());

        setContentView(layout);
    }

    private void submitRequest() {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Login required",
                    Toast.LENGTH_LONG).show();
            return;
        }

        String phone = phoneInput.getText().toString().trim();
        String amountText = amountInput.getText().toString().trim();

        if (phone.isEmpty() || amountText.isEmpty()) {
            Toast.makeText(this, "সব তথ্য পূরণ করুন",
                    Toast.LENGTH_LONG).show();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountText);
        } catch (Exception e) {
            amountInput.setError("সঠিক পরিমাণ লিখুন");
            return;
        }

        if (amount <= 0 || amount > 1000000) {
            amountInput.setError("সঠিক পরিমাণ লিখুন");
            return;
        }

        Map<String, Object> request = new HashMap<>();
        request.put("creatorId", auth.getCurrentUser().getUid());
        request.put("method", "BKASH");
        request.put("accountNumber", phone);
        request.put("amount", amount);
        request.put("currency", "BDT");
        request.put("status", "pending");
        request.put("createdAt", FieldValue.serverTimestamp());

        submitButton.setEnabled(false);

        db.collection("payoutRequests")
                .add(request)
                .addOnSuccessListener(ref -> {
                    submitButton.setEnabled(true);
                    Toast.makeText(this,
                            "bKash payout request জমা হয়েছে",
                            Toast.LENGTH_LONG).show();
                    amountInput.setText("");
                })
                .addOnFailureListener(e -> {
                    submitButton.setEnabled(true);
                    Toast.makeText(this,
                            "ব্যর্থ: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }
}
