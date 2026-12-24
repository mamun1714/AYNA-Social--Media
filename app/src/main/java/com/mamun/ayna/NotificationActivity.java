
package com.mamun.ayna;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;
import java.util.Map;

public class NotificationActivity extends Activity {

    private LinearLayout notificationList;
    private NotificationManager notificationManager;
    private ListenerRegistration listenerRegistration;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        notificationManager = new NotificationManager();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(16, 16, 16, 16);

        TextView heading = new TextView(this);
        heading.setText("AYNA Notifications");
        heading.setTextSize(23);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setPadding(0, 8, 0, 16);
        root.addView(heading);

        Button markAllButton = new Button(this);
        markAllButton.setText("Mark All as Read");
        root.addView(markAllButton);

        markAllButton.setOnClickListener(v ->
            notificationManager.markAllAsRead(
                new NotificationManager.ActionCallback() {
                    @Override
                    public void onSuccess() {
                        Toast.makeText(
                            NotificationActivity.this,
                            "All notifications marked as read",
                            Toast.LENGTH_SHORT
                        ).show();
                    }

                    @Override
                    public void onError(String error) {
                        Toast.makeText(
                            NotificationActivity.this,
                            error,
                            Toast.LENGTH_SHORT
                        ).show();
                    }
                }
            )
        );

        ScrollView scrollView = new ScrollView(this);

        notificationList = new LinearLayout(this);
        notificationList.setOrientation(LinearLayout.VERTICAL);
        notificationList.setPadding(0, 12, 0, 12);

        scrollView.addView(notificationList);
        root.addView(
            scrollView,
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1
            )
        );

        setContentView(root);

        loadNotifications();
    }

    private void loadNotifications() {

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            showMessage("Please login first.");
            return;
        }

        listenerRegistration =
            notificationManager.listenNotifications(
                new NotificationManager.NotificationCallback() {

                    @Override
                    public void onLoaded(
                        List<Map<String, Object>> notifications
                    ) {
                        runOnUiThread(() ->
                            displayNotifications(notifications)
                        );
                    }

                    @Override
                    public void onError(String error) {
                        runOnUiThread(() ->
                            showMessage("Error: " + error)
                        );
                    }
                }
            );
    }

    private void displayNotifications(
        List<Map<String, Object>> notifications
    ) {
        notificationList.removeAllViews();

        if (notifications == null || notifications.isEmpty()) {
            showMessage("No notifications yet.");
            return;
        }

        for (Map<String, Object> notification : notifications) {

            String id = getStringValue(
                notification, "notificationId"
            );

            String title = getStringValue(
                notification, "title"
            );
            if (title.isEmpty()) {
                title = getStringValue(notification, "type");
            }

            String message = getStringValue(
                notification, "message"
            );

            boolean isRead = Boolean.TRUE.equals(
                notification.get("read")
            );

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(14, 14, 14, 14);

            LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                );

            cardParams.setMargins(0, 0, 0, 12);
            card.setLayoutParams(cardParams);

            TextView titleView = new TextView(this);
            titleView.setText(
                (title.isEmpty() ? "Notification" : title)
                + (isRead ? "" : "  • NEW")
            );
            titleView.setTextSize(17);
            titleView.setTypeface(null, Typeface.BOLD);

            TextView messageView = new TextView(this);
            messageView.setText(message);
            messageView.setTextSize(15);
            messageView.setPadding(0, 8, 0, 8);

            card.addView(titleView);
            card.addView(messageView);

            if (!isRead && !id.isEmpty()) {
                Button readButton = new Button(this);
                readButton.setText("Mark as Read");

                readButton.setOnClickListener(v ->
                    notificationManager.markAsRead(
                        id,
                        new NotificationManager.ActionCallback() {
                            @Override
                            public void onSuccess() {
                                Toast.makeText(
                                    NotificationActivity.this,
                                    "Marked as read",
                                    Toast.LENGTH_SHORT
                                ).show();
                            }

                            @Override
                            public void onError(String error) {
                                Toast.makeText(
                                    NotificationActivity.this,
                                    error,
                                    Toast.LENGTH_SHORT
                                ).show();
                            }
                        }
                    )
                );

                card.addView(readButton);
            }

            if (!id.isEmpty()) {
                Button deleteButton = new Button(this);
                deleteButton.setText("Delete");

                deleteButton.setOnClickListener(v ->
                    notificationManager.deleteNotification(
                        id,
                        new NotificationManager.ActionCallback() {
                            @Override
                            public void onSuccess() {
                                Toast.makeText(
                                    NotificationActivity.this,
                                    "Notification deleted",
                                    Toast.LENGTH_SHORT
                                ).show();
                            }

                            @Override
                            public void onError(String error) {
                                Toast.makeText(
                                    NotificationActivity.this,
                                    error,
                                    Toast.LENGTH_SHORT
                                ).show();
                            }
                        }
                    )
                );

                card.addView(deleteButton);
            }

            notificationList.addView(card);
        }
    }

    private String getStringValue(
        Map<String, Object> data,
        String key
    ) {
        Object value = data.get(key);
        return value == null ? "" : String.valueOf(value);
    }

    private void showMessage(String message) {
        notificationList.removeAllViews();

        TextView textView = new TextView(this);
        textView.setText(message);
        textView.setTextSize(16);
        textView.setGravity(Gravity.CENTER);
        textView.setPadding(12, 30, 12, 30);

        notificationList.addView(textView);
    }

    @Override
    protected void onDestroy() {
        if (listenerRegistration != null) {
            listenerRegistration.remove();
            listenerRegistration = null;
        }

        super.onDestroy();
    }
}
