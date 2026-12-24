package com.mamun.ayna;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;

/**
 * AYNA Creator Studio entry screen.
 * Opens the existing creator monetization and earnings screens.
 */
public class CreatorStudioActivity extends Activity {

    private int blue = Color.rgb(23, 105, 170);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "প্রথমে লগইন করুন", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 28, 24, 28);
        root.setBackgroundColor(Color.rgb(245, 247, 251));

        TextView title = new TextView(this);
        title.setText("AYNA Creator Studio");
        title.setTextColor(blue);
        title.setTextSize(25);
        title.setTypeface(null, 1);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 12, 0, 8);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("আপনার কনটেন্ট, আয় এবং মনিটাইজেশন পরিচালনা করুন");
        subtitle.setTextColor(Color.DKGRAY);
        subtitle.setTextSize(15);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, 0, 0, 22);
        root.addView(subtitle);

        addAction(root, "Creator Monetization", ContentMonetizationActivity.class);
        addAction(root, "Creator Earnings", CreatorEarningsActivity.class);
        addAction(root, "AYNA Reels", ReelsActivity.class);

        Button back = new Button(this);
        back.setText("হোমে ফিরে যান");
        back.setOnClickListener(v -> finish());
        root.addView(back, buttonParams());

        scroll.addView(root);
        setContentView(scroll);
    }

    private void addAction(LinearLayout root, String label, Class<?> target) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(16);
        button.setOnClickListener(v -> {
            try {
                startActivity(new Intent(this, target));
            } catch (Exception e) {
                Toast.makeText(this, "এই পেজটি খোলা যায়নি", Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(button, buttonParams());
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 8, 0, 8);
        return params;
    }
}
