
package com.mamun.ayna;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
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

public class FriendActivity extends Activity {

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private FriendRequestManager requestManager;

    private LinearLayout requestList;
    private LinearLayout friendList;

    private ListenerRegistration requestListener;
    private ListenerRegistration friendListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        requestManager = new FriendRequestManager();

        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "আগে Login করুন", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        buildScreen();
        listenFriendRequests();
        listenFriends();
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(16, 16, 16, 16);
        root.setBackgroundColor(Color.rgb(245, 247, 251));

        TextView heading = new TextView(this);
        heading.setText("AYNA Friends");
        heading.setTextSize(24);
        heading.setTextColor(Color.rgb(23, 105, 170));
        heading.setTypeface(null, Typeface.BOLD);
        root.addView(heading);

        ScrollView scrollView = new ScrollView(this);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        TextView requestHeading = makeHeading("Friend Requests");
        content.addView(requestHeading);

        requestList = new LinearLayout(this);
        requestList.setOrientation(LinearLayout.VERTICAL);
        content.addView(requestList);

        TextView friendHeading = makeHeading("My Friends");
        content.addView(friendHeading);

        friendList = new LinearLayout(this);
        friendList.setOrientation(LinearLayout.VERTICAL);
        content.addView(friendList);

        scrollView.addView(content);

        root.addView(
            scrollView,
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1
            )
        );

        setContentView(root);
    }

    private TextView makeHeading(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(19);
        view.setTextColor(Color.BLACK);
        view.setTypeface(null, Typeface.BOLD);
        view.setPadding(0, 22, 0, 10);
        return view;
    }

    private void listenFriendRequests() {
        String uid = auth.getCurrentUser().getUid();

        requestListener = db.collection("users")
            .document(uid)
            .collection("friendRequests")
            .addSnapshotListener((snapshot, error) -> {

                if (error != null) {
                    showToast("Request লোড হয়নি: " + error.getMessage());
                    return;
                }

                requestList.removeAllViews();

                if (snapshot == null || snapshot.isEmpty()) {
                    addMessage(requestList, "কোনো Friend Request নেই");
                    return;
                }

                for (DocumentSnapshot doc : snapshot.getDocuments()) {
                    String senderId = doc.getId();
                    String senderName = doc.getString("fromName");

                    if (senderName == null || senderName.trim().isEmpty()) {
                        senderName = "AYNA User";
                    }

                    addRequestCard(senderId, senderName);
                }
            });
    }

    private void addRequestCard(String senderId, String senderName) {
        LinearLayout card = createCard();

        TextView name = new TextView(this);
        name.setText(senderName);
        name.setTextSize(17);
        name.setTextColor(Color.BLACK);
        name.setTypeface(null, Typeface.BOLD);
        card.addView(name);

        TextView id = new TextView(this);
        id.setText("User ID: " + senderId);
        id.setTextSize(12);
        card.addView(id);

        Button acceptButton = new Button(this);
        acceptButton.setText("Accept");

        acceptButton.setOnClickListener(v -> {
            acceptButton.setEnabled(false);

            requestManager.acceptFriendRequest(
                senderId,
                new FriendRequestManager.Callback() {
                    @Override
                    public void onSuccess(String message) {
                        showToast(message);
                    }

                    @Override
                    public void onFailure(String error) {
                        acceptButton.setEnabled(true);
                        showToast(error);
                    }
                }
            );
        });

        Button rejectButton = new Button(this);
        rejectButton.setText("Reject");

        rejectButton.setOnClickListener(v -> {
            rejectButton.setEnabled(false);

            requestManager.rejectFriendRequest(
                senderId,
                new FriendRequestManager.Callback() {
                    @Override
                    public void onSuccess(String message) {
                        showToast(message);
                    }

                    @Override
                    public void onFailure(String error) {
                        rejectButton.setEnabled(true);
                        showToast(error);
                    }
                }
            );
        });

        card.addView(acceptButton);
        card.addView(rejectButton);
        requestList.addView(card);
    }

    private void listenFriends() {
        String uid = auth.getCurrentUser().getUid();

        friendListener = db.collection("users")
            .document(uid)
            .collection("friends")
            .addSnapshotListener((snapshot, error) -> {

                if (error != null) {
                    showToast("Friends লোড হয়নি: " + error.getMessage());
                    return;
                }

                friendList.removeAllViews();

                if (snapshot == null || snapshot.isEmpty()) {
                    addMessage(friendList, "এখনো কোনো Friend নেই");
                    return;
                }

                for (DocumentSnapshot doc : snapshot.getDocuments()) {
                    String friendId = doc.getId();
                    loadFriendDetails(friendId);
                }
            });
    }

    private void loadFriendDetails(String friendId) {
        db.collection("users")
            .document(friendId)
            .get()
            .addOnSuccessListener(user -> {

                String name = user.getString("name");

                if (name == null || name.trim().isEmpty()) {
                    name = "AYNA User";
                }

                LinearLayout card = createCard();

                TextView nameView = new TextView(this);
                nameView.setText(name);
                nameView.setTextSize(17);
                nameView.setTextColor(Color.BLACK);
                nameView.setTypeface(null, Typeface.BOLD);
                card.addView(nameView);

                TextView idView = new TextView(this);
                idView.setText("User ID: " + friendId);
                idView.setTextSize(12);
                card.addView(idView);

                Button unfriendButton = new Button(this);
                unfriendButton.setText("Unfriend");

                unfriendButton.setOnClickListener(v -> {
                    new android.app.AlertDialog.Builder(this)
                        .setTitle("Unfriend")
                        .setMessage("আপনি কি এই ব্যক্তিকে Unfriend করতে চান?")
                        .setPositiveButton("হ্যাঁ", (dialog, which) -> {
                            unfriendButton.setEnabled(false);

                            db.collection("users")
                                .document(auth.getCurrentUser().getUid())
                                .collection("friends")
                                .document(friendId)
                                .delete()
                                .addOnSuccessListener(a -> {
                                    db.collection("users")
                                        .document(friendId)
                                        .collection("friends")
                                        .document(auth.getCurrentUser().getUid())
                                        .delete();

                                    showToast("Friend List থেকে সরানো হয়েছে");
                                })
                                .addOnFailureListener(e -> {
                                    unfriendButton.setEnabled(true);
                                    showToast("Unfriend করা যায়নি");
                                });
                        })
                        .setNegativeButton("না", null)
                        .show();
                });

                card.addView(unfriendButton);
                friendList.addView(card);

            })
            .addOnFailureListener(e ->
                showToast("Friend-এর তথ্য লোড হয়নি")
            );
    }

    private LinearLayout createCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(14, 12, 14, 12);
        card.setBackgroundColor(Color.WHITE);

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );

        params.setMargins(0, 5, 0, 10);
        card.setLayoutParams(params);

        return card;
    }

    private void addMessage(LinearLayout parent, String message) {
        TextView view = new TextView(this);
        view.setText(message);
        view.setTextSize(15);
        view.setGravity(Gravity.CENTER);
        view.setPadding(10, 18, 10, 18);
        parent.addView(view);
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        if (requestListener != null) {
            requestListener.remove();
        }

        if (friendListener != null) {
            friendListener.remove();
        }

        super.onDestroy();
    }
}
