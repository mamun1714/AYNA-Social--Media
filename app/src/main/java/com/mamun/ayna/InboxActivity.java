
package com.mamun.ayna;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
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
import com.google.firebase.firestore.Query;

import java.util.ArrayList;

public class InboxActivity extends Activity {

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private String uid;

    private LinearLayout root;
    private LinearLayout chatList;

    private ListenerRegistration inboxListener;

    private final ArrayList<String> userIds = new ArrayList<>();
    private final ArrayList<String> userNames = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        if (auth.getCurrentUser() == null) {
            finish();
            return;
        }

        uid = auth.getCurrentUser().getUid();

        buildScreen();
        listenInbox();
    }

    private void buildScreen() {

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(245, 247, 251));

        TextView title = new TextView(this);
        title.setText("AYNA Inbox");
        title.setTextSize(24);
        title.setTextColor(Color.rgb(23, 105, 170));
        title.setGravity(Gravity.CENTER);
        title.setPadding(12, 18, 12, 18);

        root.addView(title);

        Button newChat = new Button(this);
        newChat.setText("নতুন Message");
        newChat.setAllCaps(false);

        newChat.setOnClickListener(v -> searchUsers());

        root.addView(newChat);

        ScrollView scroll = new ScrollView(this);

        chatList = new LinearLayout(this);
        chatList.setOrientation(LinearLayout.VERTICAL);
        chatList.setPadding(10, 10, 10, 10);

        scroll.addView(chatList);

        root.addView(
                scroll,
                new LinearLayout.LayoutParams(
                        -1, 0, 1
                )
        );

        Button back = new Button(this);
        back.setText("ফিরে যান");
        back.setAllCaps(false);

        back.setOnClickListener(v -> finish());

        root.addView(back);

        setContentView(root);
    }

    private void listenInbox() {

        if (inboxListener != null) {
            inboxListener.remove();
        }

        inboxListener = db.collection("chats")
                .whereArrayContains("participants", uid)
                .addSnapshotListener((snapshot, error) -> {

                    if (error != null) {
                        toast("Inbox লোড হয়নি");
                        return;
                    }

                    if (snapshot == null) return;

                    chatList.removeAllViews();

                    if (snapshot.isEmpty()) {
                        TextView empty = new TextView(this);
                        empty.setText("এখনো কোনো Chat নেই");
                        empty.setTextSize(16);
                        empty.setPadding(15, 25, 15, 25);
                        chatList.addView(empty);
                        return;
                    }

                    for (DocumentSnapshot doc : snapshot) {

                        String chatId = doc.getId();

                        ArrayList<String> participants =
                                (ArrayList<String>) doc.get("participants");

                        if (participants == null) continue;

                        String otherUser = null;

                        for (String participant : participants) {
                            if (!participant.equals(uid)) {
                                otherUser = participant;
                                break;
                            }
                        }

                        if (otherUser == null) continue;

                        String lastMessage = doc.getString("lastMessage");

                        addChatItem(
                                chatId,
                                otherUser,
                                lastMessage
                        );
                    }
                });
    }

    private void addChatItem(
            String chatId,
            String otherUser,
            String lastMessage
    ) {

        db.collection("users")
                .document(otherUser)
                .get()
                .addOnSuccessListener(user -> {

                    String name = user.getString("name");

                    if (name == null || name.trim().isEmpty()) {
                        name = "AYNA User";
                    }

                    LinearLayout item = new LinearLayout(this);
                    item.setOrientation(LinearLayout.VERTICAL);
                    item.setPadding(15, 12, 15, 12);
                    item.setBackgroundColor(Color.WHITE);

                    LinearLayout.LayoutParams params =
                            new LinearLayout.LayoutParams(
                                    -1, -2
                            );

                    params.setMargins(0, 5, 0, 8);

                    item.setLayoutParams(params);

                    TextView userName = new TextView(this);
                    userName.setText(name);
                    userName.setTextSize(17);
                    userName.setTextColor(Color.rgb(23, 105, 170));

                    item.addView(userName);

                    TextView message = new TextView(this);
                    message.setText(
                            lastMessage == null
                                    ? "নতুন Conversation"
                                    : lastMessage
                    );

                    message.setTextSize(14);
                    message.setTextColor(Color.DKGRAY);

                    item.addView(message);

                    item.setOnClickListener(v -> {

                        Intent intent = new Intent(
                                InboxActivity.this,
                                ChatActivity.class
                        );

                        intent.putExtra("chatId", chatId);
                        intent.putExtra("receiverId", otherUser);
                        intent.putExtra("receiverName", name);

                        startActivity(intent);
                    });

                    chatList.addView(item);
                });
    }

    private void searchUsers() {

        TextView heading = new TextView(this);
        heading.setText("ব্যবহারকারীর তালিকা");

        db.collection("users")
                .limit(50)
                .get()
                .addOnSuccessListener(snapshot -> {

                    userIds.clear();
                    userNames.clear();

                    ArrayList<String> labels = new ArrayList<>();

                    for (DocumentSnapshot doc : snapshot) {

                        String id = doc.getId();

                        if (id.equals(uid)) continue;

                        String name = doc.getString("name");

                        if (name == null || name.trim().isEmpty()) {
                            name = "AYNA User";
                        }

                        userIds.add(id);
                        userNames.add(name);

                        labels.add(name);
                    }

                    if (labels.isEmpty()) {
                        toast("অন্য কোনো ব্যবহারকারী পাওয়া যায়নি");
                        return;
                    }

                    new AlertDialog.Builder(this)
                            .setTitle("নতুন Chat শুরু করুন")
                            .setItems(
                                    labels.toArray(new String[0]),
                                    (dialog, position) -> {

                                        String receiverId =
                                                userIds.get(position);

                                        String receiverName =
                                                userNames.get(position);

                                        openOrCreateChat(
                                                receiverId,
                                                receiverName
                                        );
                                    }
                            )
                            .setNegativeButton("বন্ধ", null)
                            .show();
                })
                .addOnFailureListener(e ->
                        toast("ব্যবহারকারী লোড হয়নি")
                );
    }

    private void openOrCreateChat(
            String receiverId,
            String receiverName
    ) {

        db.collection("chats")
                .whereArrayContains("participants", uid)
                .get()
                .addOnSuccessListener(snapshot -> {

                    String existingChatId = null;

                    for (DocumentSnapshot doc : snapshot) {

                        ArrayList<String> participants =
                                (ArrayList<String>) doc.get("participants");

                        if (participants != null
                                && participants.contains(receiverId)
                                && participants.size() == 2) {

                            existingChatId = doc.getId();
                            break;
                        }
                    }

                    if (existingChatId != null) {

                        openChat(
                                existingChatId,
                                receiverId,
                                receiverName
                        );

                    } else {

                        createChat(receiverId, receiverName);
                    }
                })
                .addOnFailureListener(e ->
                        toast("Chat খোলা যায়নি")
                );
    }

    private void createChat(
            String receiverId,
            String receiverName
    ) {

        java.util.HashMap<String, Object> data =
                new java.util.HashMap<>();

        ArrayList<String> participants = new ArrayList<>();
        participants.add(uid);
        participants.add(receiverId);

        data.put("participants", participants);
        data.put("lastMessage", "");
        data.put("createdAt",
                com.google.firebase.firestore.FieldValue.serverTimestamp());
        data.put("updatedAt",
                com.google.firebase.firestore.FieldValue.serverTimestamp());

        db.collection("chats")
                .add(data)
                .addOnSuccessListener(ref ->
                        openChat(
                                ref.getId(),
                                receiverId,
                                receiverName
                        )
                )
                .addOnFailureListener(e ->
                        toast("নতুন Chat তৈরি হয়নি")
                );
    }

    private void openChat(
            String chatId,
            String receiverId,
            String receiverName
    ) {

        Intent intent = new Intent(
                InboxActivity.this,
                ChatActivity.class
        );

        intent.putExtra("chatId", chatId);
        intent.putExtra("receiverId", receiverId);
        intent.putExtra("receiverName", receiverName);

        startActivity(intent);
    }

    private void toast(String message) {
        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }

    @Override
    protected void onDestroy() {

        if (inboxListener != null) {
            inboxListener.remove();
        }

        super.onDestroy();
    }
}
