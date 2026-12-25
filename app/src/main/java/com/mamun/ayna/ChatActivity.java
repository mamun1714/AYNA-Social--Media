package com.mamun.ayna;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.SetOptions;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ChatActivity extends Activity {

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private String currentUserId;
    private String chatId;
    private String receiverId;
    private String receiverName;

    private LinearLayout messageContainer;
    private ScrollView scrollView;
    private EditText messageInput;

    private ListenerRegistration messageListener;
    private boolean chatReady = false;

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

        chatId = getIntent().getStringExtra("chatId");
        receiverId = getIntent().getStringExtra("receiverId");
        receiverName = getIntent().getStringExtra("receiverName");

        if (chatId == null || chatId.trim().isEmpty()
                || receiverId == null || receiverId.trim().isEmpty()) {
            Toast.makeText(this, "চ্যাটের তথ্য পাওয়া যায়নি", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        if (currentUserId.equals(receiverId)) {
            Toast.makeText(this, "নিজের সঙ্গে চ্যাট করা যাবে না", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        if (receiverName == null || receiverName.trim().isEmpty()) {
            receiverName = "AYNA User";
        }

        createScreen();
        ensureChatDocument();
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
        title.setText(receiverName);
        title.setTextColor(Color.WHITE);
        title.setTextSize(19);
        title.setTypeface(null, Typeface.BOLD);
        title.setPadding(15, 0, 0, 0);
        header.addView(title);

        root.addView(header);

        scrollView = new ScrollView(this);
        messageContainer = new LinearLayout(this);
        messageContainer.setOrientation(LinearLayout.VERTICAL);
        messageContainer.setPadding(12, 12, 12, 12);
        scrollView.addView(messageContainer);

        LinearLayout.LayoutParams scrollParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        0,
                        1
                );
        root.addView(scrollView, scrollParams);

        LinearLayout inputArea = new LinearLayout(this);
        inputArea.setOrientation(LinearLayout.HORIZONTAL);
        inputArea.setGravity(Gravity.CENTER_VERTICAL);
        inputArea.setPadding(8, 8, 8, 8);
        inputArea.setBackgroundColor(Color.rgb(245, 245, 245));

        messageInput = new EditText(this);
        messageInput.setHint("মেসেজ লিখুন...");
        messageInput.setTextSize(16);
        messageInput.setMinHeight(48);
        messageInput.setMaxLines(4);

        LinearLayout.LayoutParams inputParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                );
        inputArea.addView(messageInput, inputParams);

        Button sendButton = new Button(this);
        sendButton.setText("পাঠান");
        inputArea.addView(sendButton);
        sendButton.setOnClickListener(v -> sendMessage());

        root.addView(inputArea);
        setContentView(root);
    }

    private void ensureChatDocument() {
        com.google.firebase.firestore.DocumentReference chatRef =
                db.collection("chats").document(chatId);

        chatRef.get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        Object participants = snapshot.get("participants");
                        if (!(participants instanceof java.util.List)
                                || !((java.util.List<?>) participants).contains(currentUserId)
                                || !((java.util.List<?>) participants).contains(receiverId)) {
                            Toast.makeText(this, "এই চ্যাটে প্রবেশের অনুমতি নেই",
                                    Toast.LENGTH_LONG).show();
                            finish();
                            return;
                        }
                        chatReady = true;
                        listenForMessages();
                        return;
                    }

                    Map<String, Object> chatData = new HashMap<>();
                    chatData.put("participants",
                            java.util.Arrays.asList(currentUserId, receiverId));
                    chatData.put("receiverName", receiverName);
                    chatData.put("updatedAt", FieldValue.serverTimestamp());

                    chatRef.set(chatData)
                            .addOnSuccessListener(unused -> {
                                chatReady = true;
                                listenForMessages();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this,
                                            "চ্যাট শুরু করা যায়নি: " + e.getMessage(),
                                            Toast.LENGTH_LONG).show());
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "চ্যাট যাচাই করা যায়নি: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
    }

    private void listenForMessages() {
        messageListener = db.collection("chats")
                .document(chatId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        Toast.makeText(
                                this,
                                "মেসেজ লোড হয়নি: " + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                        return;
                    }

                    if (snapshot == null) {
                        return;
                    }

                    messageContainer.removeAllViews();

                    for (DocumentSnapshot document : snapshot.getDocuments()) {
                        String senderId = document.getString("senderId");
                        String text = document.getString("text");

                        if (text == null) {
                            continue;
                        }

                        boolean isMine = currentUserId.equals(senderId);
                        addMessageToScreen(text, document.get("createdAt"), isMine);
                    }

                    scrollView.post(() -> scrollView.fullScroll(View.FOCUS_DOWN));
                });
    }

    private void addMessageToScreen(String message, Object timestamp, boolean isMine) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setGravity(isMine ? Gravity.END : Gravity.START);
        row.setPadding(4, 5, 4, 5);

        TextView messageView = new TextView(this);
        messageView.setText(message);
        messageView.setTextSize(16);
        messageView.setTextColor(Color.BLACK);
        messageView.setPadding(14, 10, 14, 10);

        if (isMine) {
            messageView.setBackgroundColor(Color.rgb(187, 222, 251));
        } else {
            messageView.setBackgroundColor(Color.rgb(238, 238, 238));
        }

        row.addView(messageView);

        if (timestamp instanceof com.google.firebase.Timestamp) {
            Date date = ((com.google.firebase.Timestamp) timestamp).toDate();
            SimpleDateFormat format =
                    new SimpleDateFormat("hh:mm a", Locale.getDefault());

            TextView timeView = new TextView(this);
            timeView.setText(format.format(date));
            timeView.setTextSize(10);
            timeView.setTextColor(Color.GRAY);
            row.addView(timeView);
        }

        messageContainer.addView(row);
    }

    private void sendMessage() {
        if (!chatReady) {
            Toast.makeText(this, "চ্যাট প্রস্তুত হচ্ছে, একটু অপেক্ষা করুন",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String message = messageInput.getText().toString().trim();

        if (message.isEmpty()) {
            return;
        }

        if (message.length() > 10000) {
            messageInput.setError("মেসেজ ১০,০০০ অক্ষরের মধ্যে লিখুন");
            return;
        }

        if (currentUserId == null) {
            Toast.makeText(this, "লগইন নেই", Toast.LENGTH_SHORT).show();
            return;
        }

        messageInput.setEnabled(false);

        Map<String, Object> messageData = new HashMap<>();
        messageData.put("senderId", currentUserId);
        messageData.put("receiverId", receiverId);
        messageData.put("text", message);
        messageData.put("createdAt", FieldValue.serverTimestamp());

        db.collection("chats")
                .document(chatId)
                .collection("messages")
                .add(messageData)
                .addOnSuccessListener(documentReference -> {
                    messageInput.setText("");
                    messageInput.setEnabled(true);

                    InputMethodManager imm =
                            (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) {
                        imm.hideSoftInputFromWindow(messageInput.getWindowToken(), 0);
                    }

                    Map<String, Object> chatUpdate = new HashMap<>();
                    chatUpdate.put("lastMessage", message);
                    chatUpdate.put("updatedAt", FieldValue.serverTimestamp());

                    db.collection("chats")
                            .document(chatId)
                            .update(chatUpdate)
                            .addOnFailureListener(e ->
                                    Toast.makeText(
                                            this,
                                            "চ্যাট আপডেট হয়নি: " + e.getMessage(),
                                            Toast.LENGTH_LONG
                                    ).show()
                            );
                })
                .addOnFailureListener(e -> {
                    messageInput.setEnabled(true);
                    Toast.makeText(
                            this,
                            "মেসেজ পাঠানো যায়নি: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    @Override
    protected void onDestroy() {
        if (messageListener != null) {
            messageListener.remove();
            messageListener = null;
        }
        super.onDestroy();
    }
}
