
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

public class PaymentActivity extends Activity {

    private Spinner paymentMethodSpinner;
    private EditText amountInput;
    private TextView statusText;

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
        balanceText.setText("সার্ভার থেকে ব্যালেন্স পাওয়া যায়নি");
        balanceText.setTextSize(18);
        balanceText.setTextColor(Color.BLUE);
        balanceText.setPadding(0, 10, 0, 25);
        mainLayout.addView(balanceText);

        TextView methodTitle = new TextView(this);
        methodTitle.setText("Select Payment Method");
        methodTitle.setTextSize(16);
        methodTitle.setTextColor(Color.BLACK);
        mainLayout.addView(methodTitle);

        paymentMethodSpinner = new Spinner(this);

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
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
        amountTitle.setText("Withdrawal Amount");
        amountTitle.setTextSize(16);
        amountTitle.setTextColor(Color.BLACK);
        amountTitle.setPadding(0, 20, 0, 5);
        mainLayout.addView(amountTitle);

        amountInput = new EditText(this);
        amountInput.setHint("Enter amount");
        amountInput.setInputType(8194);
        mainLayout.addView(amountInput);

        Button requestButton = new Button(this);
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
        historyText.setText("এখনো কোনো লেনদেনের তথ্য পাওয়া যায়নি।");
        historyText.setTextSize(15);
        historyText.setTextColor(Color.GRAY);
        mainLayout.addView(historyText);

        requestButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                submitWithdrawalRequest();
            }
        });

        setContentView(mainLayout);
    }

    private void submitWithdrawalRequest() {

        String amountText = amountInput.getText().toString().trim();

        if (amountText.isEmpty()) {
            amountInput.setError("টাকার পরিমাণ লিখুন");
            return;
        }

        double amount;

        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            amountInput.setError("সঠিক টাকার পরিমাণ লিখুন");
            return;
        }

        if (amount <= 0) {
            amountInput.setError("টাকার পরিমাণ শূন্যের বেশি হতে হবে");
            return;
        }

        String selectedMethod =
                paymentMethodSpinner.getSelectedItem().toString();

        statusText.setText(
                "Payment Status: Backend connection required"
        );

        Toast.makeText(
                this,
                "নির্বাচিত মাধ্যম: " + selectedMethod
                        + "\nপরিমাণ: " + amount
                        + "\nএখনো পেমেন্ট অনুরোধ পাঠানো হয়নি।",
                Toast.LENGTH_LONG
        ).show();
    }
}
