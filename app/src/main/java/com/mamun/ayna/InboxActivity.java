package com.mamun.ayna;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;

public class InboxActivity extends Activity {

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private String currentUserId;
    private LinearLayout chatList;
    private ListenerRegistration inboxListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "আগে লগইন করুন", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        currentUserId = auth.getCurrentUser().getUid();

        createScreen();
        listenForChats();
    }

    private void createScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(12, 12, 12, 12);
        header.setBackgroundColor(Color.rgb(25, 118, 210));

        Button backButton = new Button(this);
        backButton.setText("←");
        header.addView(backButton);
        backButton.setOnClickListener(v -> finish());

        TextView title = new TextView(this);
        title.setText("ইনবক্স");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20);
        title.setTypeface(null, Typeface.BOLD);
        title.setPadding(15, 0, 0, 0);
        header.addView(title);

        Button newChatButton = new Button(this);
        newChatButton.setText("নতুন চ্যাট");
        newChatButton.setAllCaps(false);
        newChatButton.setOnClickListener(v -> searchUsers());
        header.addView(newChatButton);

        root.addView(header);

        ScrollView scrollView = new ScrollView(this);
        chatList = new LinearLayout(this);
        chatList.setOrientation(LinearLayout.VERTICAL);
        chatList.setPadding(12, 12, 12, 12);
        scrollView.addView(chatList);

        root.addView(scrollView);
        setContentView(root);
    }

    private void listenForChats() {
        inboxListener = db.collection("chats")
                .whereArrayContains("participants", currentUserId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        Toast.makeText(
                                this,
                                "ইনবক্স লোড হয়নি: " + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                        return;
                    }

                    if (snapshot == null) {
                        return;
                    }

                    chatList.removeAllViews();

                    if (snapshot.isEmpty()) {
                        TextView emptyView = new TextView(this);
                        emptyView.setText("কোনো চ্যাট পাওয়া যায়নি");
                        emptyView.setTextSize(16);
                        emptyView.setTextColor(Color.GRAY);
                        emptyView.setPadding(12, 24, 12, 12);
                        chatList.addView(emptyView);
                        return;
                    }

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        String chatId = doc.getId();
                        String lastMessage = doc.getString("lastMessage");

                        String otherUser = "";
                        Object rawParticipants = doc.get("participants");
                        if (rawParticipants instanceof List<?>) {
                            for (Object item : (List<?>) rawParticipants) {
                                if (item != null && !currentUserId.equals(String.valueOf(item))) {
                                    otherUser = String.valueOf(item);
                                    break;
                                }
                            }
                        }

                        String name = doc.getString("receiverName");
                        if (name == null || name.trim().isEmpty()) {
                            name = "AYNA User";
                        }

                        LinearLayout item = new LinearLayout(this);
                        item.setOrientation(LinearLayout.VERTICAL);
                        item.setPadding(14, 12, 14, 12);
                        item.setBackgroundColor(Color.rgb(248, 249, 250));

                        LinearLayout.LayoutParams itemParams =
                                new LinearLayout.LayoutParams(
                                        LinearLayout.LayoutParams.MATCH_PARENT,
                                        LinearLayout.LayoutParams.WRAP_CONTENT
                                );
                        itemParams.setMargins(0, 0, 0, 10);
                        item.setLayoutParams(itemParams);

                        TextView nameView = new TextView(this);
                        nameView.setText(name);
                        nameView.setTextSize(17);
                        nameView.setTypeface(null, Typeface.BOLD);
                        nameView.setTextColor(Color.BLACK);
                        item.addView(nameView);

                        TextView message = new TextView(this);
                        message.setText(
                                (lastMessage == null || lastMessage.trim().isEmpty())
                                        ? "চ্যাট শুরু করুন"
                                        : lastMessage
                        );
                        message.setTextSize(14);
                        message.setTextColor(Color.DKGRAY);
                        message.setPadding(0, 4, 0, 0);
                        item.addView(message);

                        final String finalChatId = chatId;
                        final String finalOtherUser = otherUser;
                        final String finalName = name;

                        item.setOnClickListener(v -> {

                            Intent intent = new Intent(
                                    InboxActivity.this,
                                    ChatActivity.class
                            );

                            intent.putExtra("chatId", finalChatId);
                            intent.putExtra("receiverId", finalOtherUser);
                            intent.putExtra("receiverName", finalName);

                            startActivity(intent);
                        });

                        chatList.addView(item);

                        if (!finalOtherUser.isEmpty()) {
                            db.collection("publicProfiles").document(finalOtherUser).get()
                                    .addOnSuccessListener(userDoc -> {
                                        String peerName = userDoc.getString("name");
                                        if (peerName != null && !peerName.trim().isEmpty()) {
                                            nameView.setText(peerName);
                                        }
                                    });
                        }
                    }
                });
    }

    private void searchUsers() {

        TextView heading = new TextView(this);
        heading.setText("ব্যবহারকারীর তালিকা");

        db.collection("publicProfiles")
                .limit(50)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (DocumentSnapshot userDoc : queryDocumentSnapshots.getDocuments()) {
                        String userId = userDoc.getId();
                        if (userId.equals(currentUserId)) {
                            continue;
                        }

                        String userName = userDoc.getString("name");
                        if (userName == null || userName.trim().isEmpty()) {
                            userName = "AYNA User";
                        }

                        final String targetUserId = userId;
                        final String targetUserName = userName;
                        final String generatedChatId =
                                (currentUserId.compareTo(targetUserId) < 0)
                                        ? currentUserId + "_" + targetUserId
                                        : targetUserId + "_" + currentUserId;

                        TextView userRow = new TextView(this);
                        userRow.setText(targetUserName);
                        userRow.setTextSize(16);
                        userRow.setTextColor(Color.BLACK);
                        userRow.setPadding(12, 12, 12, 12);

                        userRow.setOnClickListener(v -> {
                            Intent intent = new Intent(
                                    InboxActivity.this,
                                    ChatActivity.class
                            );
                            intent.putExtra("chatId", generatedChatId);
                            intent.putExtra("receiverId", targetUserId);
                            intent.putExtra("receiverName", targetUserName);
                            startActivity(intent);
                        });

                        chatList.addView(userRow);
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(
                                this,
                                "ব্যবহারকারী লোড হয়নি: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
    }

    @Override
    protected void onDestroy() {
        if (inboxListener != null) {
            inboxListener.remove();
            inboxListener = null;
        }
        super.onDestroy();
    }
}
