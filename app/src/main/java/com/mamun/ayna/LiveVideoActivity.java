package com.mamun.ayna;
import android.Manifest;
public void onLeaveChannel(RtcStats stats) {
import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.SurfaceView;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

import io.agora.rtc2.ChannelMediaOptions;
import io.agora.rtc2.Constants;
import io.agora.rtc2.IRtcEngineEventHandler;
import io.agora.rtc2.RtcEngine;
import io.agora.rtc2.video.VideoCanvas;

public class LiveVideoActivity extends Activity {

    // নিজের প্রকৃত Agora App ID এখানে বসাতে হবে।
    private static final String AGORA_APP_ID = "YOUR_AGORA_APP_ID";

    // App Certificate চালু থাকলে Token Server প্রয়োজন।
    private static final String AGORA_TOKEN = null;

    private static final int PERMISSION_REQUEST_CODE = 101;

    private RtcEngine rtcEngine;
    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private TextView statusText;
    private Button startButton;
    private Button joinButton;
    private Button leaveButton;

    private FrameLayout localContainer;
    private FrameLayout remoteContainer;

    private boolean joined = false;
    private boolean joining = false;
    private boolean leaving = false;

    private boolean isBroadcaster = false;
    private boolean pendingStart = false;
    private boolean lookingForLive = false;

    private boolean liveRecordCreated = false;
    private boolean activityDestroyed = false;
    private boolean engineDestroyRequested = false;

    private String channelName = "";
    private int remoteHostUid = 0;

    private final IRtcEngineEventHandler eventHandler =
            new IRtcEngineEventHandler() {

        @Override
        public void onJoinChannelSuccess(
                String channel, int uid, int elapsed) {

            runOnUiThread(() -> {

                joined = true;
                joining = false;

                if (activityDestroyed || leaving) {
                    if (rtcEngine != null) {
                        rtcEngine.leaveChannel();
                    }
                    return;
                }

                if (isBroadcaster) {
                    statusText.setText("আপনি Live করছেন");
                    updateLiveStatus("LIVE");
                } else {
                    statusText.setText("আপনি Live দেখছেন");
                }

                startButton.setEnabled(false);
                joinButton.setEnabled(false);
                leaveButton.setEnabled(true);
            });
        }

        @Override
        public void onUserJoined(int uid, int elapsed) {

            runOnUiThread(() -> {

                if (activityDestroyed || isBroadcaster || rtcEngine == null) {
                    return;
                }

                if (remoteHostUid != 0 && remoteHostUid != uid) {
                    return;
                }

                remoteHostUid = uid;
                remoteContainer.removeAllViews();

                SurfaceView remoteView =
                        new SurfaceView(LiveVideoActivity.this);

                remoteContainer.addView(
                        remoteView,
                        new FrameLayout.LayoutParams(-1, -1)
                );

                rtcEngine.setupRemoteVideo(
                        new VideoCanvas(
                                remoteView,
                                Constants.RENDER_MODE_HIDDEN,
                                uid
                        )
                );

                statusText.setText("Live ভিডিও চলছে");
            });
        }

        @Override
        public void onUserOffline(int uid, int reason) {

            runOnUiThread(() -> {

                if (activityDestroyed || isBroadcaster) {
                    return;
                }

                if (uid == remoteHostUid || remoteHostUid == 0) {
                    remoteHostUid = 0;
                    remoteContainer.removeAllViews();
                    statusText.setText("Live সম্প্রচারক চলে গেছেন");
                }
            });
        }

        @Override
        public void onError(int err) {

            runOnUiThread(() -> {

                if (activityDestroyed) {
                    return;
                }

                statusText.setText(
                        "Agora Error: " + err + " - "
                                + RtcEngine.getErrorDescription(err)
                );

                // leaving চলাকালে error এলে state রিসেট করে leaving flag নষ্ট করবেন না।
                if (!leaving && (joining || (!joined && isBroadcaster))) {
                    joining = false;

                    if (isBroadcaster && liveRecordCreated) {
                        updateLiveStatus("FAILED");
                    }

                    if (rtcEngine != null && isBroadcaster) {
                        rtcEngine.stopPreview();
                    }

                    resetSessionState(true);
                }
            });
        }
@Override 
public void onLeaveChannel(RtcStats stats) {
            runOnUiThread(() -> {

                joined = false;
                joining = false;

                if (activityDestroyed) {
                    destroyAgoraEngine();
                    return;
                }

                resetSessionState(true);
                statusText.setText("Live বন্ধ হয়েছে");
            });
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        createInterface();
        initializeAgora();
    }

    private void createInterface() {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(15, 15, 15, 15);
        layout.setBackgroundColor(Color.rgb(20, 20, 20));

        TextView title = new TextView(this);
        title.setText("AYNA LIVE VIDEO");
        title.setTextSize(24);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);

        statusText = new TextView(this);
        statusText.setText("Live প্রস্তুত হচ্ছে...");
        statusText.setTextSize(17);
        statusText.setTextColor(Color.WHITE);
        statusText.setGravity(Gravity.CENTER);
        statusText.setPadding(10, 15, 10, 15);

        localContainer = new FrameLayout(this);
        localContainer.setBackgroundColor(Color.BLACK);

        remoteContainer = new FrameLayout(this);
        remoteContainer.setBackgroundColor(Color.DKGRAY);

        LinearLayout.LayoutParams videoParams =
                new LinearLayout.LayoutParams(-1, 0, 1);

        layout.addView(title);
        layout.addView(statusText);
        layout.addView(localContainer, videoParams);
        layout.addView(remoteContainer, videoParams);

        startButton = createButton("Start Live");
        joinButton = createButton("Join Live");
        leaveButton = createButton("Leave Live");

        layout.addView(startButton);
        layout.addView(joinButton);
        layout.addView(leaveButton);

        startButton.setOnClickListener(v -> startLive());
        joinButton.setOnClickListener(v -> joinLive());
        leaveButton.setOnClickListener(v -> leaveLive());

        setContentView(layout);
        leaveButton.setEnabled(false);
    }

    private Button createButton(String text) {

        Button button = new Button(this);
        button.setText(text);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.setMargins(0, 5, 0, 5);
        button.setLayoutParams(params);

        return button;
    }

    private void initializeAgora() {

        if (AGORA_APP_ID.equals("YOUR_AGORA_APP_ID")
                || AGORA_APP_ID.trim().isEmpty()) {

            statusText.setText("প্রকৃত Agora App ID সেট করুন");
            startButton.setEnabled(false);
            joinButton.setEnabled(false);
            return;
        }

        try {
            rtcEngine = RtcEngine.create(
                    getBaseContext(),
                    AGORA_APP_ID,
                    eventHandler
            );

            rtcEngine.enableVideo();
            rtcEngine.enableAudio();

            statusText.setText("Agora প্রস্তুত");

        } catch (Exception e) {

            rtcEngine = null;
            statusText.setText(
                    "Agora চালু করা যায়নি: " + e.getMessage()
            );
        }
    }

    private void startLive() {

        if (!checkLogin() || !checkAgora()) {
            return;
        }

        if (joined || joining || pendingStart
                || lookingForLive || leaving) {
            return;
        }

        if (!hasCameraPermissions()) {

            pendingStart = true;

            requestPermissions(
                    new String[]{
                            Manifest.permission.CAMERA,
                            Manifest.permission.RECORD_AUDIO
                    },
                    PERMISSION_REQUEST_CODE
            );
            return;
        }

        startLiveNow();
    } 

    private void startLiveNow() {

        if (joined || joining || rtcEngine == null
                || activityDestroyed || leaving) {
            return;
        }

        if (!checkLogin()) {
            return;
        }

        pendingStart = false;
        isBroadcaster = true;
        liveRecordCreated = false;
        remoteHostUid = 0;

        channelName = "ayna_live_"
                + auth.getCurrentUser().getUid();

        localContainer.removeAllViews();
        remoteContainer.removeAllViews();

        SurfaceView localView = new SurfaceView(this);

        localContainer.addView(
                localView,
                new FrameLayout.LayoutParams(-1, -1)
        );

        rtcEngine.setupLocalVideo(
                new VideoCanvas(
                        localView,
                        Constants.RENDER_MODE_HIDDEN,
                        0
                )
        );

        rtcEngine.startPreview();

        startButton.setEnabled(false);
        joinButton.setEnabled(false);
        leaveButton.setEnabled(true);

        statusText.setText("Live তথ্য সংরক্ষণ হচ্ছে...");

        startFirebaseLiveRecord();
    }

    private void startFirebaseLiveRecord() {

        if (auth.getCurrentUser() == null) {
            leaveLive();
            return;
        }

        String uid = auth.getCurrentUser().getUid();

        Map<String, Object> liveData = new HashMap<>();
        liveData.put("hostId", uid);
        liveData.put("channelName", channelName);
        liveData.put("status", "STARTING");
        liveData.put("createdAt", FieldValue.serverTimestamp());

        db.collection("liveStreams")
                .document(channelName)
                .set(liveData)
                .addOnSuccessListener(unused -> {

                    liveRecordCreated = true;

                    if (leaving || activityDestroyed) {
                        updateLiveStatus("ENDED");
                        return;
                    }

                    if (rtcEngine != null) {
                        joinAgoraChannel(true);
                    }
                })
                .addOnFailureListener(e -> {

                    if (activityDestroyed) {
                        return;
                    }

                    if (rtcEngine != null) {
                        rtcEngine.stopPreview();
                    }

                    resetSessionState(true);

                    statusText.setText(
                            "Live তথ্য সংরক্ষণ ব্যর্থ: "
                                    + e.getMessage()
                    );
                });
    }

    private void updateLiveStatus(String status) {

        if (channelName == null || channelName.trim().isEmpty()) {
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("status", status);

        if ("LIVE".equals(status)) {
            updates.put("startedAt", FieldValue.serverTimestamp());
        } else if ("ENDED".equals(status) || "FAILED".equals(status)) {
            updates.put("endedAt", FieldValue.serverTimestamp());
        }

        db.collection("liveStreams")
                .document(channelName)
                .update(updates)
                .addOnFailureListener(e -> {

                    if (!activityDestroyed) {
                        runOnUiThread(() -> {
                            if (!activityDestroyed) {
                                statusText.setText(
                                        "Firebase Status Update ব্যর্থ: "
                                                + e.getMessage()
                                );
                            }
                        });
                    }
                });
    }

    private void joinLive() {

        if (!checkLogin() || !checkAgora()) {
            return;
        }

        if (joined || joining || pendingStart
                || lookingForLive || leaving) {
            return;
        }

        isBroadcaster = false;
        lookingForLive = true;
        remoteHostUid = 0;
        channelName = "";

        startButton.setEnabled(false);
        joinButton.setEnabled(false);

        statusText.setText("চালু Live খোঁজা হচ্ছে...");

        db.collection("liveStreams")
                .whereEqualTo("status", "LIVE")
                .limit(10)
                .get()
                .addOnSuccessListener(snapshot -> {

                    lookingForLive = false;

                    if (activityDestroyed || leaving) {
                        return;
                    }

                    String foundChannel = "";
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        String candidate = doc.getString("channelName");
                        if (candidate != null && !candidate.trim().isEmpty()) {
                            foundChannel = candidate.trim();
                            break;
                        }
                    }

                    if (foundChannel.isEmpty()) {
                        statusText.setText(
                                "এই মুহূর্তে কোনো Live চালু নেই"
                        );
                        resetSessionState(true);
                        return;
                    }

                    channelName = foundChannel;
                    joinAgoraChannel(false);
                })
                .addOnFailureListener(e -> {

                    lookingForLive = false;

                    if (activityDestroyed || leaving) {
                        return;
                    }

                    statusText.setText(
                            "Live খুঁজে পাওয়া যায়নি: " + e.getMessage()
                    );

                    resetSessionState(true);
                });
    }

    private void joinAgoraChannel(boolean broadcaster) {

        if (rtcEngine == null || activityDestroyed || leaving) {
            return;
        }

        ChannelMediaOptions options = new ChannelMediaOptions();

        options.channelProfile =
                Constants.CHANNEL_PROFILE_LIVE_BROADCASTING;

        options.clientRoleType = broadcaster
                ? Constants.CLIENT_ROLE_BROADCASTER
                : Constants.CLIENT_ROLE_AUDIENCE;

        options.publishCameraTrack = broadcaster;
        options.publishMicrophoneTrack = broadcaster;
        options.autoSubscribeAudio = true;
        options.autoSubscribeVideo = true;

        joining = true;

        int result = rtcEngine.joinChannel(
                AGORA_TOKEN,
                channelName,
                0,
                options
        );

        if (result != 0) {

            joining = false;

            statusText.setText(
                    "Live সংযোগ ব্যর্থ: " + result
            );

            if (broadcaster) {
                rtcEngine.stopPreview();

                if (liveRecordCreated) {
                    updateLiveStatus("FAILED");
                }
            }

            resetSessionState(true);

        } else {
            statusText.setText("Live সংযোগ হচ্ছে...");
        }
    }

    private boolean hasCameraPermissions() {

        return checkSelfPermission(
                Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(
                Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults
        );

        if (requestCode != PERMISSION_REQUEST_CODE) {
            return;
        }

        pendingStart = false;

        if (activityDestroyed) {
            return;
        }

        boolean cameraGranted = false;
        boolean audioGranted = false;

        for (int i = 0; i < permissions.length; i++) {

            if (i >= grantResults.length) {
                continue;
            }

            if (Manifest.permission.CAMERA.equals(permissions[i])) {
                cameraGranted =
                        grantResults[i]
                                == PackageManager.PERMISSION_GRANTED;
            }

            if (Manifest.permission.RECORD_AUDIO.equals(permissions[i])) {
                audioGranted =
                        grantResults[i]
                                == PackageManager.PERMISSION_GRANTED;
            }
        }

        if (cameraGranted && audioGranted) {
            startLiveNow();
        } else {

            statusText.setText(
                    "Live করতে Camera ও Microphone অনুমতি দিন"
            );

            resetSessionState(true);
        }
    }

    private void leaveLive() {

        if (leaving) {
            return;
        }

        leaving = true;
        pendingStart = false;
        lookingForLive = false;

        boolean wasBroadcaster = isBroadcaster;

        if (wasBroadcaster && liveRecordCreated) {
            updateLiveStatus("ENDED");
        }

        if (rtcEngine != null && wasBroadcaster) {
            rtcEngine.stopPreview();
        }

        if (rtcEngine != null && (joined || joining)) {

            statusText.setText("Live বন্ধ হচ্ছে...");

            int result = rtcEngine.leaveChannel();

            if (result != 0) {
                joined = false;
                joining = false;
                resetSessionState(true);
                statusText.setText("Live বন্ধ হয়েছে");
            }

            return;
        }

        joined = false;
        joining = false;
        resetSessionState(true);
        statusText.setText("Live বন্ধ হয়েছে");
    }

    private void resetSessionState(boolean enableControls) {

        joined = false;
        joining = false;
        leaving = false;
        isBroadcaster = false;
        pendingStart = false;
        lookingForLive = false;
        liveRecordCreated = false;
        remoteHostUid = 0;
        channelName = "";

        if (!activityDestroyed) {
            localContainer.removeAllViews();
            remoteContainer.removeAllViews();

            startButton.setEnabled(enableControls);
            joinButton.setEnabled(enableControls);
            leaveButton.setEnabled(false);
        }
    }

    private boolean checkLogin() {

        if (auth.getCurrentUser() == null) {
            statusText.setText("প্রথমে Login করুন");
            return false;
        }

        return true;
    }

    private boolean checkAgora() {

        if (rtcEngine == null) {
            statusText.setText("Agora SDK প্রস্তুত নয়");
            return false;
        }

        return true;
    }

    private void destroyAgoraEngine() {

        if (rtcEngine == null || engineDestroyRequested) {
            return;
        }

        engineDestroyRequested = true;

        RtcEngine.destroy();
        rtcEngine = null;
    }

    @Override
    protected void onDestroy() {

        activityDestroyed = true;
        leaving = true;
        pendingStart = false;
        lookingForLive = false;

        if (isBroadcaster && liveRecordCreated) {
            updateLiveStatus("ENDED");
        }

        if (rtcEngine != null) {

            rtcEngine.stopPreview();

            if (joined || joining) {
                rtcEngine.leaveChannel();
            } else {
                destroyAgoraEngine();
            }
        }

        super.onDestroy();
    }
}
