
package com.mamun.ayna.bank;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.View;
import android.widget.*;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;

import java.util.HashMap;
import java.util.Map;

public class BankPaymentActivity extends Activity {

    private Spinner bankSpinner;
    private EditText otherBankInput;
    private EditText holderInput, accountInput, amountInput;
    private Button submitButton;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private String[] banks = {
        "National Bank",
        "Islami Bank Bangladesh",
        "Sonali Bank",
        "Dutch-Bangla Bank",
        "Other Bank"
    };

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
        title.setText("AYNA Bank Payment");
        title.setTextSize(22);
        layout.addView(title);

        TextView bankLabel = new TextView(this);
        bankLabel.setText("Select Bank");
        bankLabel.setTextSize(16);
        layout.addView(bankLabel);

        bankSpinner = new Spinner(this);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
            this,
            android.R.layout.simple_spinner_item,
            banks
        );

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        );

        bankSpinner.setAdapter(adapter);
        layout.addView(bankSpinner);

        otherBankInput = new EditText(this);
        otherBankInput.setHint("Other Bank Name");
        otherBankInput.setVisibility(View.GONE);
        layout.addView(otherBankInput);

        bankSpinner.setOnItemSelectedListener(
            new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(
                    AdapterView<?> parent,
                    View view,
                    int position,
                    long id
                ) {
                    if (position == 4) {
                        otherBankInput.setVisibility(View.VISIBLE);
                    } else {
                        otherBankInput.setVisibility(View.GONE);
                    }
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                }
            }
        );

        holderInput = new EditText(this);
        holderInput.setHint("Account Holder Name");
        layout.addView(holderInput);

        accountInput = new EditText(this);
        accountInput.setHint("Bank Account Number");
        layout.addView(accountInput);

        amountInput = new EditText(this);
        amountInput.setHint("Amount (BDT)");
        amountInput.setInputType(8194);
        layout.addView(amountInput);

        submitButton = new Button(this);
        submitButton.setText("Submit Bank Request");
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

        String bank;

        if (bankSpinner.getSelectedItemPosition() == 4) {
            bank = otherBankInput.getText().toString().trim();
        } else {
            bank = bankSpinner.getSelectedItem().toString();
        }

        String holder = holderInput.getText().toString().trim();
        String account = accountInput.getText().toString().trim();
        String amountText = amountInput.getText().toString().trim();

        if (bank.isEmpty() || holder.isEmpty()
            || account.isEmpty() || amountText.isEmpty()) {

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
        request.put("method", "BANK");
        request.put("bankName", bank);
        request.put("accountName", holder);
        request.put("accountNumber", account);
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
                    "Bank payout request জমা হয়েছে",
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
