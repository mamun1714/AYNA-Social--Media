
package com.mamun.ayna;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.SurfaceView;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import io.agora.rtc2.ChannelMediaOptions;
import io.agora.rtc2.Constants;
import io.agora.rtc2.IRtcEngineEventHandler;
import io.agora.rtc2.RtcEngine;
import io.agora.rtc2.RtcStats;
import io.agora.rtc2.video.VideoCanvas;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class LiveVideoActivity extends Activity {

    private static final String AGORA_APP_ID =
            "YOUR_AGORA_APP_ID";

    // App Certificate বন্ধ থাকলে null ব্যবহার করা যায়।
    // Certificate চালু থাকলে নিরাপদ Token Server প্রয়োজন।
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
    private boolean isBroadcaster = false;
    private boolean pendingStart = false;

    private String channelName = "";

    private final IRtcEngineEventHandler eventHandler =
            new IRtcEngineEventHandler() {

        @Override
        public void onJoinChannelSuccess(
                String channel, int uid, int elapsed) {

            runOnUiThread(() -> {

                joined = true;

                statusText.setText(
                        isBroadcaster
                        ? "আপনি Live করছেন"
                        : "আপনি Live দেখছেন"
                );

                startButton.setEnabled(false);
                joinButton.setEnabled(false);
                leaveButton.setEnabled(true);

                if (isBroadcaster) {
                    db.collection("liveStreams")
                            .document(channelName)
                            .update("status", "LIVE");
                }
            });
        }

        @Override
        public void onUserJoined(int uid, int elapsed) {

            runOnUiThread(() -> {

                if (isBroadcaster || rtcEngine == null) {
                    return;
                }

                remoteContainer.removeAllViews();

                SurfaceView remoteView =
                        new SurfaceView(LiveVideoActivity.this);

                remoteContainer.addView(
                        remoteView,
                        new FrameLayout.LayoutParams(
                                -1, -1
                        )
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

                remoteContainer.removeAllViews();

                statusText.setText(
                        "Live সম্প্রচারক চলে গেছেন"
                );
            });
        }

        @Override
        public void onError(int err) {

            runOnUiThread(() -> {

                statusText.setText(
                        "Agora Error: " + err
                );

                if (isBroadcaster && !joined
                        && !channelName.isEmpty()) {

                    db.collection("liveStreams")
                            .document(channelName)
                            .update("status", "FAILED");
                }
            });
        }

        @Override
        public void onLeaveChannel(RtcStats stats) {

            runOnUiThread(() -> {

                joined = false;

                statusText.setText("Live বন্ধ হয়েছে");

                remoteContainer.removeAllViews();
                localContainer.removeAllViews();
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
                new LinearLayout.LayoutParams(
                        -1, 0, 1
                );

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

            statusText.setText(
                    "প্রকৃত Agora App ID সেট করুন"
            );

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

            statusText.setText(
                    "Agora চালু করা যায়নি: " + e.getMessage()
            );

            rtcEngine = null;
        }
    }

    private void startLive() {

        if (!checkLogin() || !checkAgora()) {
            return;
        }

        if (joined || pendingStart) {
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

        if (joined || rtcEngine == null) {
            return;
        }

        if (!checkLogin()) {
            return;
        }

        isBroadcaster = true;

        channelName = "ayna_live_" +
                auth.getCurrentUser().getUid();

        localContainer.removeAllViews();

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

        statusText.setText(
                "Live তথ্য সংরক্ষণ হচ্ছে..."
        );

        startFirebaseLiveRecord();
    }

    private void startFirebaseLiveRecord() {

        String uid = auth.getCurrentUser().getUid();

        Map<String, Object> liveData = new HashMap<>();

        liveData.put("hostId", uid);
        liveData.put("channelName", channelName);
        liveData.put("status", "STARTING");
        liveData.put(
                "createdAt",
                FieldValue.serverTimestamp()
        );

        db.collection("liveStreams")
                .document(channelName)
                .set(liveData)
                .addOnSuccessListener(unused -> {

                    if (rtcEngine != null) {
                        joinAgoraChannel(true);
                    }
                })
                .addOnFailureListener(e -> {

                    statusText.setText(
                            "Live তথ্য সংরক্ষণ ব্যর্থ"
                    );

                    rtcEngine.stopPreview();

                    localContainer.removeAllViews();

                    startButton.setEnabled(true);
                    joinButton.setEnabled(true);
                });
    }

    private void joinLive() {

        if (!checkLogin() || !checkAgora()) {
            return;
        }

        if (joined || pendingStart) {
            return;
        }

        isBroadcaster = false;

        startButton.setEnabled(false);
        joinButton.setEnabled(false);

        statusText.setText("চালু Live খোঁজা হচ্ছে...");

        db.collection("liveStreams")
                .whereEqualTo("status", "LIVE")
                .limit(1)
                .get()
                .addOnSuccessListener(snapshot -> {

                    if (snapshot.isEmpty()) {

                        statusText.setText(
                                "এই মুহূর্তে কোনো Live চালু নেই"
                        );

                        startButton.setEnabled(true);
                        joinButton.setEnabled(true);

                        return;
                    }

                    DocumentSnapshot live =
                            snapshot.getDocuments().get(0);

                    channelName =
                            live.getString("channelName");

                    if (channelName == null
                            || channelName.trim().isEmpty()) {

                        statusText.setText(
                                "Live Channel পাওয়া যায়নি"
                        );

                        startButton.setEnabled(true);
                        joinButton.setEnabled(true);

                        return;
                    }

                    joinAgoraChannel(false);
                })
                .addOnFailureListener(e -> {

                    statusText.setText(
                            "Live খুঁজে পাওয়া যায়নি"
                    );

                    startButton.setEnabled(true);
                    joinButton.setEnabled(true);
                });
    }

    private void joinAgoraChannel(boolean broadcaster) {

        if (rtcEngine == null) {
            statusText.setText("Agora SDK প্রস্তুত নয়");
            return;
        }

        ChannelMediaOptions options =
                new ChannelMediaOptions();

        options.channelProfile =
                Constants.CHANNEL_PROFILE_LIVE_BROADCASTING;

        options.clientRoleType = broadcaster
                ? Constants.CLIENT_ROLE_BROADCASTER
                : Constants.CLIENT_ROLE_AUDIENCE;

        options.publishCameraTrack = broadcaster;
        options.publishMicrophoneTrack = broadcaster;

        options.autoSubscribeAudio = true;
        options.autoSubscribeVideo = true;

        int result = rtcEngine.joinChannel(
                AGORA_TOKEN,
                channelName,
                0,
                options
        );

        if (result != 0) {

            statusText.setText(
                    "Live সংযোগ ব্যর্থ: " + result
            );

            startButton.setEnabled(true);
            joinButton.setEnabled(true);

            if (broadcaster) {
                db.collection("liveStreams")
                        .document(channelName)
                        .update("status", "FAILED");
            }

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
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode != PERMISSION_REQUEST_CODE) {
            return;
        }

        pendingStart = false;

        boolean cameraGranted = false;
        boolean audioGranted = false;

        for (int i = 0; i < permissions.length; i++) {

            if (i >= grantResults.length) {
                continue;
            }

            if (permissions[i].equals(
                    Manifest.permission.CAMERA)) {

                cameraGranted =
                        grantResults[i]
                        == PackageManager.PERMISSION_GRANTED;
            }

            if (permissions[i].equals(
                    Manifest.permission.RECORD_AUDIO)) {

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

            startButton.setEnabled(true);
            joinButton.setEnabled(true);
        }
    }

    private void leaveLive() {

        boolean wasBroadcaster = isBroadcaster;

        if (rtcEngine != null) {

            if (wasBroadcaster) {
                rtcEngine.stopPreview();
            }

            if (joined) {
                rtcEngine.leaveChannel();
            }
        }

        if (wasBroadcaster
                && auth.getCurrentUser() != null
                && !channelName.isEmpty()) {

            db.collection("liveStreams")
                    .document(channelName)
                    .update(
                            "status", "ENDED",
                            "endedAt",
                            FieldValue.serverTimestamp()
                    );
        }

        joined = false;
        pendingStart = false;

        startButton.setEnabled(true);
        joinButton.setEnabled(true);
        leaveButton.setEnabled(false);

        localContainer.removeAllViews();
        remoteContainer.removeAllViews();

        statusText.setText("Live বন্ধ হয়েছে");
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

            statusText.setText(
                    "Agora SDK প্রস্তুত নয়"
            );

            return false;
        }

        return true;
    }

    @Override
    protected void onDestroy() {

        if (rtcEngine != null) {

            if (joined) {
                rtcEngine.leaveChannel();
            }

            rtcEngine.stopPreview();

            RtcEngine.destroy();

            rtcEngine = null;
        }

        super.onDestroy();
    }
}
