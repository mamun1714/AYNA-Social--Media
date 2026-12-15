
package com.mamun.ayna.payout;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.widget.*;
import android.graphics.Color;

import com.mamun.ayna.bkash.BkashPaymentActivity;
import com.mamun.ayna.nagad.NagadPaymentActivity;
import com.mamun.ayna.bank.BankPaymentActivity;

public class OwnerPayoutActivity extends Activity {

    private LinearLayout layout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(30, 30, 30, 30);
        layout.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);
        title.setText("AYNA Owner Payout");
        title.setTextSize(25);
        layout.addView(title);

        TextView info = new TextView(this);
        info.setText("আপনার পছন্দের পেমেন্ট পদ্ধতি নির্বাচন করুন।");
        info.setTextSize(16);
        layout.addView(info);

        addPaymentButton("bKash", BkashPaymentActivity.class);
        addPaymentButton("Nagad", NagadPaymentActivity.class);
        addPaymentButton("Bank Account", BankPaymentActivity.class);

        setContentView(layout);
    }

    private void addPaymentButton(
            String name,
            Class<?> activityClass) {

        Button button = new Button(this);
        button.setText(name + " Payout");
        layout.addView(button);

        button.setOnClickListener(v -> {
            Intent intent = new Intent(
                    OwnerPayoutActivity.this,
                    activityClass
            );
            startActivity(intent);
        });
    }
}
