
package com.mamun.ayna.payments;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class PaymentActivity extends Activity {

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private Spinner paymentMethodSpinner;
    private EditText amountInput;
    private TextView statusText;
    private Button requestButton;

    private final String[] paymentMethods = {
            "bKash",
            "Nagad",
            "Rocket",
            "Upay",
            "Bank Account"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        createPaymentScreen();
    }

    private void createPaymentScreen() {

        LinearLayout mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        mainLayout.setPadding(30, 30, 30, 30);
        mainLayout.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);
        title.setText("AYNA Payment");
        title.setTextSize(25);
        title.setTextColor(Color.BLACK);
        title.setGravity(Gravity.CENTER);
        title.setPadding(10, 20, 10, 25);
        mainLayout.addView(title);

        TextView balanceTitle = new TextView(this);
        balanceTitle.setText("Available Balance");
        balanceTitle.setTextSize(17);
        balanceTitle.setTextColor(Color.DKGRAY);
        mainLayout.addView(balanceTitle);

        TextView balanceText = new TextView(this);
        balanceText.setText("ব্যালেন্স সার্ভার থেকে যাচাই করা হবে");
        balanceText.setTextSize(16);
        balanceText.setTextColor(Color.BLUE);
        balanceText.setPadding(0, 10, 0, 25);
        mainLayout.addView(balanceText);

        TextView methodTitle = new TextView(this);
        methodTitle.setText("Select Payment Method");
        methodTitle.setTextSize(16);
        methodTitle.setTextColor(Color.BLACK);
        mainLayout.addView(methodTitle);

        paymentMethodSpinner = new Spinner(this);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                paymentMethods
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        paymentMethodSpinner.setAdapter(adapter);
        mainLayout.addView(paymentMethodSpinner);

        TextView amountTitle = new TextView(this);
        amountTitle.setText("Withdrawal Amount (BDT)");
        amountTitle.setTextSize(16);
        amountTitle.setTextColor(Color.BLACK);
        amountTitle.setPadding(0, 20, 0, 5);
        mainLayout.addView(amountTitle);

        amountInput = new EditText(this);
        amountInput.setHint("Enter amount");
        amountInput.setInputType(8194);
        mainLayout.addView(amountInput);

        requestButton = new Button(this);
        requestButton.setText("Request Withdrawal");
        mainLayout.addView(requestButton);

        statusText = new TextView(this);
        statusText.setText("Payment Status: Not submitted");
        statusText.setTextSize(15);
        statusText.setTextColor(Color.DKGRAY);
        statusText.setPadding(0, 25, 0, 15);
        mainLayout.addView(statusText);

        TextView historyTitle = new TextView(this);
        historyTitle.setText("Transaction History");
        historyTitle.setTextSize(19);
        historyTitle.setTextColor(Color.BLACK);
        historyTitle.setPadding(0, 20, 0, 10);
        mainLayout.addView(historyTitle);

        TextView historyText = new TextView(this);
        historyText.setText(
                "অনুরোধ জমা হলে Admin পর্যালোচনা করবেন।"
        );
        historyText.setTextSize(15);
        historyText.setTextColor(Color.GRAY);
        mainLayout.addView(historyText);

        requestButton.setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        submitWithdrawalRequest();
                    }
                }
        );

        setContentView(mainLayout);
    }

    private void submitWithdrawalRequest() {

        if (auth.getCurrentUser() == null) {
            Toast.makeText(
                    this,
                    "প্রথমে Login করুন",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        String amountText =
                amountInput.getText().toString().trim();

        if (amountText.isEmpty()) {
            amountInput.setError("টাকার পরিমাণ লিখুন");
            return;
        }

        double amount;

        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            amountInput.setError("সঠিক পরিমাণ লিখুন");
            return;
        }

        if (Double.isNaN(amount) ||
                Double.isInfinite(amount) ||
                amount <= 0 ||
                amount > 1000000) {
            amountInput.setError("সঠিক পরিমাণ লিখুন");
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        String selectedMethod =
                paymentMethodSpinner.getSelectedItem().toString();

        Map<String, Object> request = new HashMap<>();
        request.put("userId", uid);
        request.put("amount", amount);
        request.put("currency", "BDT");
        request.put("method", selectedMethod);
        request.put("status", "PENDING");
        request.put("createdAt", FieldValue.serverTimestamp());

        requestButton.setEnabled(false);
        statusText.setText("অনুরোধ পাঠানো হচ্ছে...");

        db.collection("withdrawalRequests")
                .add(request)
                .addOnSuccessListener(documentReference -> {

                    statusText.setText(
                            "অনুরোধ জমা হয়েছে: PENDING"
                    );

                    amountInput.setText("");

                    Toast.makeText(
                            this,
                            "Withdrawal request submitted",
                            Toast.LENGTH_LONG
                    ).show();

                    requestButton.setEnabled(true);
                })
                .addOnFailureListener(e -> {

                    statusText.setText(
                            "অনুরোধ ব্যর্থ: " + e.getMessage()
                    );

                    Toast.makeText(
                            this,
                            "Firebase Error: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();

                    requestButton.setEnabled(true);
                });
    }
}
