
package com.mamun.ayna;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.EditText;
import android.widget.Button;
import android.widget.Toast;
import android.util.Patterns;
import android.text.InputType;

import com.google.firebase.FirebaseException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.FirebaseFirestoreException;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class LoginActivity extends Activity {

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    private LinearLayout loginCard;
    private LinearLayout signupCard;
    private LinearLayout step1Layout;
    private LinearLayout step2Layout;
    private LinearLayout step3Layout;
    private LinearLayout phoneRowLayout;

    private EditText nameField, dobField, countryField;
    private EditText emailField, passwordField;
    private EditText phoneField, otpField;

    private Spinner countrySpinner, phoneCodeSpinner;

    private Button loginButton;
    private Button phoneLoginButton;
    private Button backToEmailLoginButton;
    private Button openSignupButton;
    private Button forgotButton;

    private Button nextStep1Button;
    private Button nextStep2Button;
    private Button backStepButton;
    private Button backToLoginButton;

    private Button registerButton;
    private Button sendOtpButton;
    private Button verifyOtpButton;
    private Button saveProfileButton;

    private TextView statusText;
    private TextView stepTitleText;

    private String verificationId;
    private PhoneAuthProvider.ForceResendingToken resendToken;

    private int currentSignupStep = 1;

    private final String[] countries = {
        "Bangladesh",
        "India",
        "Pakistan",
        "Nepal",
        "United States",
        "United Kingdom",
        "Saudi Arabia",
        "United Arab Emirates",
        "Malaysia",
        "Other"
    };

    private String[] phoneDialCodes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            auth = FirebaseAuth.getInstance();
            db = FirebaseFirestore.getInstance();

            createScreen();

            if (auth.getCurrentUser() != null) {
                checkUserProfile();
            }
        } catch (Throwable error) {
            android.util.Log.e("AYNA_STARTUP", "LoginActivity startup failed", error);
            showStartupError(error);
        }
    }

    private void showStartupError(Throwable error) {
        StringBuilder details = new StringBuilder();
        details.append("AYNA could not start. Startup error:\n\n");
        details.append(error.getClass().getName());
        if (error.getMessage() != null) {
            details.append("\n").append(error.getMessage());
        }
        for (StackTraceElement element : error.getStackTrace()) {
            details.append("\n at ").append(element.toString());
        }

        TextView errorView = new TextView(this);
        errorView.setText(details.toString());
        errorView.setTextSize(13);
        errorView.setTextColor(Color.BLACK);
        errorView.setPadding(24, 24, 24, 24);
        errorView.setTextIsSelectable(true);

        ScrollView errorScroll = new ScrollView(this);
        errorScroll.setFillViewport(true);
        errorScroll.addView(errorView);
        setContentView(errorScroll);
    }

    private GradientDrawable createBoxBackground(
            int fillColor,
            int strokeColor,
            float radius) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fillColor);
        drawable.setCornerRadius(radius);
        drawable.setStroke(2, strokeColor);
        return drawable;
    }

    private void styleInput(EditText editText) {
        editText.setPadding(24, 22, 24, 22);
        editText.setTextSize(15);
        editText.setTextColor(Color.rgb(25, 25, 25));
        editText.setHintTextColor(Color.rgb(120, 125, 130));

        editText.setBackground(
            createBoxBackground(
                Color.rgb(245, 247, 250),
                Color.rgb(208, 215, 222),
                18f
            )
        );

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );

        params.setMargins(0, 0, 0, 16);
        editText.setLayoutParams(params);
    }

    private void stylePrimaryButton(Button button, int bgColor) {
        button.setTextColor(Color.WHITE);
        button.setTextSize(15);
        button.setPadding(24, 22, 24, 22);

        button.setBackground(
            createBoxBackground(bgColor, bgColor, 18f)
        );

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );

        params.setMargins(0, 0, 0, 14);
        button.setLayoutParams(params);
    }

    private void styleSecondaryButton(Button button) {
        button.setTextColor(Color.rgb(23, 105, 170));
        button.setTextSize(14);
        button.setPadding(20, 18, 20, 18);

        button.setBackground(
            createBoxBackground(
                Color.rgb(238, 245, 252),
                Color.rgb(23, 105, 170),
                18f
            )
        );

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );

        params.setMargins(0, 0, 0, 14);
        button.setLayoutParams(params);
    }

    private void createScreen() {

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(Color.rgb(236, 241, 247));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER);
        page.setPadding(28, 36, 28, 36);

        ImageView appLogo = new ImageView(this);
        appLogo.setImageResource(R.drawable.ayna_brand_logo);
        appLogo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(112, 112);
        logoParams.setMargins(0, 0, 0, 10);
        page.addView(appLogo, logoParams);

        TextView title = new TextView(this);
        title.setText("AYNA");
        title.setTextSize(36);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setTextColor(Color.rgb(23, 105, 170));
        title.setGravity(Gravity.CENTER);
        page.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("AYNA Social Media");
        subtitle.setTextSize(17);
        subtitle.setTextColor(Color.rgb(80, 90, 100));
        subtitle.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams subtitleParams =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );

        subtitleParams.setMargins(0, 4, 0, 20);
        subtitle.setLayoutParams(subtitleParams);
        page.addView(subtitle);

        statusText = new TextView(this);
        statusText.setTextSize(14);
        statusText.setTextColor(Color.rgb(23, 105, 170));
        statusText.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams statusParams =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );

        statusParams.setMargins(0, 0, 0, 12);
        statusText.setLayoutParams(statusParams);
        page.addView(statusText);

        nameField = new EditText(this);
        nameField.setHint("Your Full Name");
        styleInput(nameField);

        dobField = new EditText(this);
        dobField.setHint("Date of Birth (DD/MM/YYYY)");
        dobField.setInputType(
            InputType.TYPE_CLASS_DATETIME |
            InputType.TYPE_DATETIME_VARIATION_DATE
        );
        styleInput(dobField);

        countrySpinner = new Spinner(this);

        ArrayAdapter<String> countryAdapter =
            new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                countries
            );

        countryAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        );

        countrySpinner.setAdapter(countryAdapter);

        countrySpinner.setBackground(
            createBoxBackground(
                Color.rgb(245, 247, 250),
                Color.rgb(208, 215, 222),
                18f
            )
        );

        LinearLayout.LayoutParams spinnerParams =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );

        spinnerParams.setMargins(0, 0, 0, 14);
        countrySpinner.setLayoutParams(spinnerParams);

        countryField = new EditText(this);
        countryField.setHint("Country or Region");
        countryField.setText("Bangladesh");
        styleInput(countryField);

        emailField = new EditText(this);
        emailField.setHint("Email Address");
        emailField.setInputType(
            InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        );
        styleInput(emailField);

        passwordField = new EditText(this);
        passwordField.setHint("Password");
        passwordField.setInputType(
            InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_VARIATION_PASSWORD
        );
        styleInput(passwordField);

        phoneRowLayout = new LinearLayout(this);
        phoneRowLayout.setOrientation(LinearLayout.HORIZONTAL);
        phoneRowLayout.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout.LayoutParams rowParams =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );

        rowParams.setMargins(0, 0, 0, 16);
        phoneRowLayout.setLayoutParams(rowParams);

        phoneCodeSpinner = new Spinner(this);

        phoneDialCodes = getResources().getStringArray(
            R.array.ayna_country_codes
        );

        ArrayAdapter<String> codeAdapter =
            new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                phoneDialCodes
            );

        codeAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        );

        phoneCodeSpinner.setAdapter(codeAdapter);
        phoneCodeSpinner.setSelection(0);

        phoneCodeSpinner.setBackground(
            createBoxBackground(
                Color.rgb(245, 247, 250),
                Color.rgb(208, 215, 222),
                18f
            )
        );

        phoneCodeSpinner.setPadding(16, 20, 12, 20);

        LinearLayout.LayoutParams codeParams =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );

        codeParams.setMargins(0, 0, 10, 0);
        phoneCodeSpinner.setLayoutParams(codeParams);

        phoneField = new EditText(this);
        phoneField.setHint("Phone Number");
        phoneField.setInputType(InputType.TYPE_CLASS_PHONE);
        styleInput(phoneField);

        LinearLayout.LayoutParams phoneParams =
            new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            );

        phoneParams.setMargins(0, 0, 0, 0);
        phoneField.setLayoutParams(phoneParams);

        otpField = new EditText(this);
        otpField.setHint("Enter 6-digit OTP");
        otpField.setInputType(InputType.TYPE_CLASS_NUMBER);
        styleInput(otpField);

        loginCard = new LinearLayout(this);
        loginCard.setOrientation(LinearLayout.VERTICAL);
        loginCard.setPadding(24, 24, 24, 24);

        loginCard.setBackground(
            createBoxBackground(
                Color.WHITE,
                Color.rgb(220, 226, 232),
                24f
            )
        );

        loginButton = new Button(this);
        loginButton.setText("Login with Email");
        stylePrimaryButton(
            loginButton,
            Color.rgb(23, 105, 170)
        );
        loginButton.setOnClickListener(v -> loginUser());

        phoneLoginButton = new Button(this);
        phoneLoginButton.setText("Login with Phone Number");
        styleSecondaryButton(phoneLoginButton);
        phoneLoginButton.setOnClickListener(
            v -> showPhoneLoginMode()
        );

        backToEmailLoginButton = new Button(this);
        backToEmailLoginButton.setText("Back to Email Login");
        styleSecondaryButton(backToEmailLoginButton);
        backToEmailLoginButton.setOnClickListener(
            v -> showLoginMode()
        );

        openSignupButton = new Button(this);
        openSignupButton.setText("Create New Account");
        stylePrimaryButton(
            openSignupButton,
            Color.rgb(34, 139, 87)
        );
        openSignupButton.setOnClickListener(
            v -> showSignupStep(1)
        );

        forgotButton = new Button(this);
        forgotButton.setText("Forgot Password?");
        styleSecondaryButton(forgotButton);
        forgotButton.setOnClickListener(v -> resetPassword());

        signupCard = new LinearLayout(this);
        signupCard.setOrientation(LinearLayout.VERTICAL);
        signupCard.setPadding(24, 24, 24, 24);

        signupCard.setBackground(
            createBoxBackground(
                Color.WHITE,
                Color.rgb(220, 226, 232),
                24f
            )
        );

        signupCard.setVisibility(View.GONE);

        stepTitleText = new TextView(this);
        stepTitleText.setTextSize(17);
        stepTitleText.setTextColor(Color.rgb(23, 105, 170));
        stepTitleText.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams stepTitleParams =
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            );

        stepTitleParams.setMargins(0, 0, 0, 16);
        stepTitleText.setLayoutParams(stepTitleParams);

        step1Layout = new LinearLayout(this);
        step1Layout.setOrientation(LinearLayout.VERTICAL);

        step2Layout = new LinearLayout(this);
        step2Layout.setOrientation(LinearLayout.VERTICAL);

        step3Layout = new LinearLayout(this);
        step3Layout.setOrientation(LinearLayout.VERTICAL);

        nextStep1Button = new Button(this);
        nextStep1Button.setText("Next");
        stylePrimaryButton(
            nextStep1Button,
            Color.rgb(23, 105, 170)
        );
        nextStep1Button.setOnClickListener(
            v -> validateAndGoStep2()
        );

        nextStep2Button = new Button(this);
        nextStep2Button.setText("Next");
        stylePrimaryButton(
            nextStep2Button,
            Color.rgb(23, 105, 170)
        );
        nextStep2Button.setOnClickListener(
            v -> validateAndGoStep3()
        );

        sendOtpButton = new Button(this);
        sendOtpButton.setText("Send OTP");
        stylePrimaryButton(
            sendOtpButton,
            Color.rgb(23, 105, 170)
        );
        sendOtpButton.setOnClickListener(v -> sendOtp());

        verifyOtpButton = new Button(this);
        verifyOtpButton.setText("Verify OTP & Continue");
        stylePrimaryButton(
            verifyOtpButton,
            Color.rgb(34, 139, 87)
        );
        verifyOtpButton.setOnClickListener(v -> verifyOtp());

        registerButton = new Button(this);
        registerButton.setText("Create Account");
        stylePrimaryButton(
            registerButton,
            Color.rgb(34, 139, 87)
        );
        registerButton.setOnClickListener(v -> registerUser());

        backStepButton = new Button(this);
        backStepButton.setText("Previous Step");
        styleSecondaryButton(backStepButton);
        backStepButton.setOnClickListener(
            v -> goPreviousSignupStep()
        );

        backToLoginButton = new Button(this);
        backToLoginButton.setText("Back to Login");
        styleSecondaryButton(backToLoginButton);
        backToLoginButton.setOnClickListener(
            v -> showLoginMode()
        );

        saveProfileButton = new Button(this);
        saveProfileButton.setText("Complete Profile");
        stylePrimaryButton(
            saveProfileButton,
            Color.rgb(34, 139, 87)
        );
        saveProfileButton.setVisibility(View.GONE);
        saveProfileButton.setOnClickListener(v -> saveProfile());

        // title, subtitle and statusText were already added to page above.
        signupCard.addView(stepTitleText);
        signupCard.addView(step1Layout);
        signupCard.addView(step2Layout);
        signupCard.addView(step3Layout);
        signupCard.addView(backStepButton);
        signupCard.addView(backToLoginButton);

        page.addView(loginCard);
        page.addView(signupCard);
        page.addView(saveProfileButton);

        scrollView.addView(page);
        setContentView(scrollView);

        showLoginMode();
    }

    private void detachFromParent(View view) {
        if (view != null && view.getParent() instanceof ViewGroup) {
            ((ViewGroup) view.getParent()).removeView(view);
        }
    }

    private void rebuildPhoneRow(boolean enabled) {
        detachFromParent(phoneCodeSpinner);
        detachFromParent(phoneField);

        phoneRowLayout.removeAllViews();

        phoneCodeSpinner.setEnabled(enabled);
        phoneField.setEnabled(enabled);

        phoneRowLayout.addView(phoneCodeSpinner);
        phoneRowLayout.addView(phoneField);
    }

    private void showLoginMode() {

        currentSignupStep = 1;

        loginCard.setVisibility(View.VISIBLE);
        signupCard.setVisibility(View.GONE);
        saveProfileButton.setVisibility(View.GONE);

        loginButton.setVisibility(View.VISIBLE);
        phoneLoginButton.setVisibility(View.VISIBLE);
        openSignupButton.setVisibility(View.VISIBLE);
        forgotButton.setVisibility(View.VISIBLE);

        detachFromParent(emailField);
        detachFromParent(passwordField);
        detachFromParent(phoneRowLayout);
        detachFromParent(otpField);
        detachFromParent(sendOtpButton);
        detachFromParent(verifyOtpButton);
        detachFromParent(phoneLoginButton);

        loginCard.removeAllViews();

        loginCard.addView(emailField);
        loginCard.addView(passwordField);
        loginCard.addView(loginButton);
        loginCard.addView(phoneLoginButton);
        loginCard.addView(openSignupButton);
        loginCard.addView(forgotButton);

        statusText.setText("");
    }

    private void showPhoneLoginMode() {

        loginCard.setVisibility(View.VISIBLE);
        signupCard.setVisibility(View.GONE);
        saveProfileButton.setVisibility(View.GONE);

        detachFromParent(emailField);
        detachFromParent(passwordField);
        detachFromParent(phoneRowLayout);
        detachFromParent(otpField);
        detachFromParent(sendOtpButton);
        detachFromParent(verifyOtpButton);
        detachFromParent(backToEmailLoginButton);

        rebuildPhoneRow(true);

        phoneField.setVisibility(View.VISIBLE);
        otpField.setVisibility(View.VISIBLE);
        sendOtpButton.setVisibility(View.VISIBLE);
        verifyOtpButton.setVisibility(View.VISIBLE);

        loginCard.removeAllViews();

        loginCard.addView(phoneRowLayout);
        loginCard.addView(sendOtpButton);
        loginCard.addView(otpField);
        loginCard.addView(verifyOtpButton);
        loginCard.addView(backToEmailLoginButton);

        statusText.setText("ফোন নম্বর দিয়ে লগইন করুন");
    }

    private void showSignupStep(int step) {

        currentSignupStep = step;

        loginCard.setVisibility(View.GONE);
        signupCard.setVisibility(View.VISIBLE);
        saveProfileButton.setVisibility(View.GONE);

        detachFromParent(nameField);
        detachFromParent(dobField);
        detachFromParent(countrySpinner);
        detachFromParent(countryField);
        detachFromParent(emailField);
        detachFromParent(passwordField);
        detachFromParent(phoneRowLayout);
        detachFromParent(otpField);
        detachFromParent(sendOtpButton);
        detachFromParent(verifyOtpButton);
        detachFromParent(registerButton);

        step1Layout.removeAllViews();
        step2Layout.removeAllViews();
        step3Layout.removeAllViews();

        backStepButton.setVisibility(View.VISIBLE);
        backToLoginButton.setVisibility(View.VISIBLE);

        if (step == 1) {

            stepTitleText.setText("ধাপ ১/৩: আপনার নাম লিখুন");

            step1Layout.addView(nameField);
            step1Layout.addView(nextStep1Button);

            step1Layout.setVisibility(View.VISIBLE);
            step2Layout.setVisibility(View.GONE);
            step3Layout.setVisibility(View.GONE);

        } else if (step == 2) {

            stepTitleText.setText(
                "ধাপ ২/৩: জন্ম তারিখ ও দেশ/অঞ্চল"
            );

            TextView dobLabel = new TextView(this);
            dobLabel.setText("জন্ম তারিখ");
            dobLabel.setTextSize(13);
            dobLabel.setTextColor(Color.rgb(70, 80, 90));

            TextView countryLabel = new TextView(this);
            countryLabel.setText("দেশ বা অঞ্চল");
            countryLabel.setTextSize(13);
            countryLabel.setTextColor(Color.rgb(70, 80, 90));

            step2Layout.addView(dobLabel);
            step2Layout.addView(dobField);
            step2Layout.addView(countryLabel);
            step2Layout.addView(countrySpinner);
            step2Layout.addView(countryField);
            step2Layout.addView(nextStep2Button);

            step1Layout.setVisibility(View.GONE);
            step2Layout.setVisibility(View.VISIBLE);
            step3Layout.setVisibility(View.GONE);

        } else {

            stepTitleText.setText(
                "ধাপ ৩/৩: ইমেইল ও পাসওয়ার্ড দিয়ে অ্যাকাউন্ট"
            );

            step3Layout.addView(emailField);
            step3Layout.addView(passwordField);
            step3Layout.addView(registerButton);

            step1Layout.setVisibility(View.GONE);
            step2Layout.setVisibility(View.GONE);
            step3Layout.setVisibility(View.VISIBLE);
        }
    }

    private void validateAndGoStep2() {

        String name = nameField.getText().toString().trim();

        if (name.isEmpty()) {
            nameField.setError("Full name required");
            return;
        }

        showSignupStep(2);
    }

    private void validateAndGoStep3() {

        String dob = dobField.getText().toString().trim();
        String country = getSelectedCountry();

        if (dob.isEmpty()) {
            dobField.setError("Date of birth required");
            return;
        }

        if (country.isEmpty()) {
            countryField.setError("Country required");
            return;
        }

        showSignupStep(3);
    }

    private void goPreviousSignupStep() {

        if (currentSignupStep > 1) {
            showSignupStep(currentSignupStep - 1);
        } else {
            showLoginMode();
        }
    }

    private String getSelectedCountry() {

        String customCountry =
            countryField.getText().toString().trim();

        if (!customCountry.isEmpty() &&
                !"Bangladesh".equalsIgnoreCase(customCountry)) {
            return customCountry;
        }

        if (countrySpinner != null &&
                countrySpinner.getSelectedItem() != null) {

            String selected =
                countrySpinner.getSelectedItem().toString().trim();

            if (!"Other".equalsIgnoreCase(selected)) {
                return selected;
            }
        }

        return customCountry;
    }

    private String getSelectedDialCode() {

        if (phoneCodeSpinner != null &&
                phoneCodeSpinner.getSelectedItem() != null) {

            String selected =
                phoneCodeSpinner.getSelectedItem().toString().trim();

            int separator = selected.indexOf(" (");

            if (separator > 0) {
                selected = selected.substring(0, separator).trim();
            }

            String digits = selected.replaceAll("[^0-9]", "");

            if (!digits.isEmpty()) {
                return "+" + digits;
            }
        }

        return "+880";
    }

    private String normalizePhone(String rawPhone) {

        if (rawPhone == null) {
            return "";
        }

        String cleaned =
            rawPhone.trim().replaceAll("[^0-9+]", "");

        if (cleaned.isEmpty()) {
            return "";
        }

        if (cleaned.startsWith("+")) {

            String digits =
                cleaned.substring(1).replaceAll("[^0-9]", "");

            if (digits.length() < 8 || digits.length() > 15) {
                return "";
            }

            return "+" + digits;
        }

        String dialCode = getSelectedDialCode();
        String dialDigits = dialCode.substring(1);

        String localDigits =
            cleaned.replaceAll("[^0-9]", "");

        if (localDigits.isEmpty()) {
            return "";
        }

        if (localDigits.startsWith(dialDigits)) {

            if (localDigits.length() < 8 ||
                    localDigits.length() > 15) {
                return "";
            }

            return "+" + localDigits;
        }

        if ("+880".equals(dialCode) &&
                localDigits.startsWith("0")) {
            localDigits = localDigits.substring(1);
        }

        String finalNumber = dialDigits + localDigits;

        if (finalNumber.length() < 8 ||
                finalNumber.length() > 15) {
            return "";
        }

        return "+" + finalNumber;
    }

    private void sendOtp() {

        String phone = normalizePhone(
            phoneField.getText().toString()
        );

        if (phone.isEmpty()) {
            phoneField.setError("Enter valid phone number");
            return;
        }

        sendOtpButton.setEnabled(false);
        statusText.setText("OTP পাঠানো হচ্ছে...");

        PhoneAuthOptions.Builder builder =
            PhoneAuthOptions.newBuilder(auth)
                .setPhoneNumber(phone)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(this)
                .setCallbacks(
                    new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {

                        @Override
                        public void onVerificationCompleted(
                                PhoneAuthCredential credential) {

                            sendOtpButton.setEnabled(true);
                            signInWithPhoneCredential(credential);
                        }

                        @Override
                        public void onVerificationFailed(
                                FirebaseException e) {

                            sendOtpButton.setEnabled(true);
                            statusText.setText("");

                            showMessage(
                                "OTP failed: " + e.getMessage()
                            );
                        }

                        @Override
                        public void onCodeSent(
                                String newVerificationId,
                                PhoneAuthProvider.ForceResendingToken token) {

                            verificationId = newVerificationId;
                            resendToken = token;

                            sendOtpButton.setEnabled(true);

                            statusText.setText(
                                "OTP পাঠানো হয়েছে। নিচে OTP দিন।"
                            );

                            showMessage("OTP sent to " + phone);
                        }
                    }
                );

        if (resendToken != null) {
            builder.setForceResendingToken(resendToken);
        }

        PhoneAuthProvider.verifyPhoneNumber(builder.build());
    }

    private void verifyOtp() {

        String code = otpField.getText().toString().trim();

        if (code.length() != 6) {
            otpField.setError("Enter valid 6-digit OTP");
            return;
        }

        if (verificationId == null ||
                verificationId.isEmpty()) {
            showMessage("Please tap Send OTP first");
            return;
        }

        PhoneAuthCredential credential =
            PhoneAuthProvider.getCredential(
                verificationId,
                code
            );

        signInWithPhoneCredential(credential);
    }

    private void signInWithPhoneCredential(
            PhoneAuthCredential credential) {

        statusText.setText("যাচাই করা হচ্ছে...");

        auth.signInWithCredential(credential)
            .addOnCompleteListener(this, task -> {

                if (task.isSuccessful()) {
                    checkUserProfile();

                } else {

                    statusText.setText("");

                    String error = task.getException() != null
                        ? task.getException().getMessage()
                        : "Unknown error";

                    showMessage("Phone login failed: " + error);
                }
            });
    }

    private boolean validEmail(String email) {

        return email != null &&
            !email.isEmpty() &&
            Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    private void loginUser() {

        String email =
            emailField.getText().toString().trim();

        String password =
            passwordField.getText().toString();

        if (!validEmail(email)) {
            emailField.setError("Enter a valid email address");
            return;
        }

        if (password.isEmpty()) {
            passwordField.setError("Password required");
            return;
        }

        loginButton.setEnabled(false);

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this, task -> {

                loginButton.setEnabled(true);

                if (task.isSuccessful()) {
                    checkUserProfile();

                } else {

                    String error = task.getException() != null
                        ? task.getException().getMessage()
                        : "Unknown error";

                    showMessage("Login failed: " + error);
                }
            });
    }

    private void registerUser() {

        String name =
            nameField.getText().toString().trim();

        String dob =
            dobField.getText().toString().trim();

        String country = getSelectedCountry();

        String email =
            emailField.getText().toString().trim();

        String password =
            passwordField.getText().toString();

        if (name.isEmpty()) {
            showSignupStep(1);
            nameField.setError("Full name required");
            return;
        }

        if (dob.isEmpty()) {
            showSignupStep(2);
            dobField.setError("Date of birth required");
            return;
        }

        if (country.isEmpty()) {
            showSignupStep(2);
            countryField.setError("Country required");
            return;
        }

        if (!validEmail(email)) {
            emailField.setError("Enter a valid email address");
            return;
        }

        if (password.length() < 6) {
            passwordField.setError(
                "Password must be at least 6 characters"
            );
            return;
        }

        registerButton.setEnabled(false);

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this, task -> {

                registerButton.setEnabled(true);

                if (task.isSuccessful()) {
                    saveProfile();

                } else {

                    Exception exception = task.getException();
                    String error = exception != null
                        ? exception.getMessage()
                        : "Unknown error";

                    String errorCode = exception instanceof FirebaseAuthException
                        ? ((FirebaseAuthException) exception).getErrorCode()
                        : "";

                    if ("ERROR_EMAIL_ALREADY_IN_USE".equals(errorCode)
                            || (error != null && error.toLowerCase(java.util.Locale.ROOT)
                                .contains("already in use"))) {
                        // This email already has an account. Return to login
                        // and keep the entered credentials so the user can sign in.
                        showLoginMode();
                        emailField.setText(email);
                        passwordField.setText(password);
                        showMessage(
                            "এই ইমেইলে AYNA অ্যাকাউন্ট আগে থেকেই আছে। এখন Login with Email চাপুন।"
                        );
                    } else {
                        showMessage("Registration failed: " + error);
                    }
                }
            });
    }

    private void resetPassword() {

        String email =
            emailField.getText().toString().trim();

        if (!validEmail(email)) {
            emailField.setError(
                "Enter your registered email address"
            );
            return;
        }

        auth.sendPasswordResetEmail(email)
            .addOnCompleteListener(this, task -> {

                if (task.isSuccessful()) {

                    showMessage(
                        "Password reset link sent to your email"
                    );

                } else {

                    String error = task.getException() != null
                        ? task.getException().getMessage()
                        : "Unknown error";

                    showMessage("Reset failed: " + error);
                }
            });
    }

    private void checkUserProfile() {

        FirebaseUser currentUser = auth.getCurrentUser();

        if (currentUser == null) {
            statusText.setText("");
            return;
        }

        final String userId = currentUser.getUid();
        statusText.setText("প্রোফাইল যাচাই করা হচ্ছে...");

        // Always check the server first so a stale offline cache cannot
        // bypass a recent account suspension or incorrectly create a profile.
        db.collection("users")
            .document(userId)
            .get(Source.SERVER)
            .addOnSuccessListener(document -> {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                statusText.setText("");

                if (!document.exists()) {
                    showProfileCompletion();
                    return;
                }

                if ("suspended".equalsIgnoreCase(
                        document.getString("accountStatus") == null
                            ? ""
                            : document.getString("accountStatus").trim())) {
                    auth.signOut();
                    showLoginMode();
                    showMessage("এই অ্যাকাউন্টটি Admin সাময়িকভাবে বন্ধ করেছেন।");
                    return;
                }

                String profileName = document.getString("name");
                syncPublicProfile(
                    userId,
                    profileName == null ? "AYNA User" : profileName
                );
            })
            .addOnFailureListener(error -> {
                // The Android Firestore SDK uses its own gRPC transport. If that
                // transport reports UNAVAILABLE/offline, retry the same secured
                // document read through Firestore's HTTPS REST endpoint.
                // Firebase ID-token auth is still evaluated by Firestore Security Rules.
                checkProfileViaRest(currentUser, userId, error);
            });
    }

    // HTTPS fallback for devices/networks where Firestore SDK gRPC cannot connect.
    // This is a server read authenticated with the current Firebase ID token;
    // it does not bypass Firestore Security Rules or use cached profile data.
    private void checkProfileViaRest(
            FirebaseUser currentUser,
            String userId,
            Throwable sdkError) {

        android.util.Log.w(
            "AYNA_FIRESTORE",
            "Firestore SDK read failed; trying authenticated HTTPS REST read. uid=" + userId,
            sdkError
        );

        currentUser.getIdToken(false).addOnCompleteListener(this, tokenTask -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }

            if (!tokenTask.isSuccessful()
                    || tokenTask.getResult() == null
                    || tokenTask.getResult().getToken() == null) {
                statusText.setText("");
                Exception tokenError = tokenTask.getException();
                showMessage("Firebase session token failed: " +
                    (tokenError == null ? "Unknown token error" : tokenError.getMessage()));
                return;
            }

            final String idToken = tokenTask.getResult().getToken();

            new Thread(() -> {
                HttpURLConnection connection = null;
                int responseCode = -1;
                String responseBody = "";
                String requestError = null;

                try {
                    URL url = new URL(
                        "https://firestore.googleapis.com/v1/projects/ayna-ffdf5"
                        + "/databases/(default)/documents/users/" + userId
                    );

                    connection = (HttpURLConnection) url.openConnection();
                    connection.setRequestMethod("GET");
                    connection.setConnectTimeout(15000);
                    connection.setReadTimeout(15000);
                    connection.setRequestProperty("Authorization", "Bearer " + idToken);
                    connection.setRequestProperty("Accept", "application/json");

                    responseCode = connection.getResponseCode();
                    InputStream stream = responseCode >= 200 && responseCode < 400
                        ? connection.getInputStream()
                        : connection.getErrorStream();

                    if (stream != null) {
                        StringBuilder body = new StringBuilder();
                        try (BufferedReader reader = new BufferedReader(
                                new InputStreamReader(stream, "UTF-8"))) {
                            String line;
                            while ((line = reader.readLine()) != null) {
                                body.append(line);
                            }
                        }
                        responseBody = body.toString();
                    }
                } catch (Exception error) {
                    requestError = error.getClass().getSimpleName()
                        + ": " + error.getMessage();
                } finally {
                    if (connection != null) {
                        connection.disconnect();
                    }
                }

                final int finalCode = responseCode;
                final String finalBody = responseBody;
                final String finalError = requestError;

                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    statusText.setText("");

                    if (finalError != null) {
                        android.util.Log.e(
                            "AYNA_FIRESTORE",
                            "Firestore HTTPS fallback connection failed: " + finalError,
                            sdkError
                        );
                        showMessage(
                            "Firestore SDK and HTTPS connection failed: " + finalError
                        );
                        return;
                    }

                    if (finalCode == 404) {
                        // The authenticated server confirms that this user has no profile document.
                        showProfileCompletion();
                        return;
                    }

                    if (finalCode != 200) {
                        android.util.Log.e(
                            "AYNA_FIRESTORE",
                            "Firestore HTTPS fallback returned HTTP " + finalCode
                                + ": " + finalBody,
                            sdkError
                        );
                        showMessage(
                            "Firestore server returned HTTP " + finalCode
                                + ". Check Firestore access and project status."
                        );
                        return;
                    }

                    try {
                        JSONObject document = new JSONObject(finalBody);
                        JSONObject fields = document.optJSONObject("fields");

                        JSONObject statusField = fields == null
                            ? null : fields.optJSONObject("accountStatus");
                        String accountStatus = statusField == null
                            ? "" : statusField.optString("stringValue", "");

                        if ("suspended".equalsIgnoreCase(accountStatus.trim())) {
                            auth.signOut();
                            showLoginMode();
                            showMessage("এই অ্যাকাউন্টটি Admin সাময়িকভাবে বন্ধ করেছেন।");
                            return;
                        }

                        JSONObject nameField = fields == null
                            ? null : fields.optJSONObject("name");
                        String profileName = nameField == null
                            ? "AYNA User" : nameField.optString("stringValue", "AYNA User");

                        syncPublicProfile(
                            userId,
                            profileName.trim().isEmpty() ? "AYNA User" : profileName
                        );
                    } catch (Exception parseError) {
                        android.util.Log.e(
                            "AYNA_FIRESTORE",
                            "Could not parse Firestore HTTPS response: " + finalBody,
                            parseError
                        );
                        showMessage("Firestore profile response could not be read.");
                    }
                });
            }, "AYNA-Firestore-HTTPS-Fallback").start();
        });
    }

    // Show the real Firestore failure code and root-cause chain on screen.
    // This is diagnostic only; it does not bypass security rules or authorize login.
    private void showFirestoreDiagnostic(Throwable error, boolean cachedProfileFound) {
        StringBuilder details = new StringBuilder();
        details.append("AYNA Firestore connection failed\n");

        if (error instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException firestoreError =
                (FirebaseFirestoreException) error;
            details.append("Firestore code: ")
                .append(firestoreError.getCode().name())
                .append("\n");
        } else {
            details.append("Error type: ")
                .append(error.getClass().getName())
                .append("\n");
        }

        details.append("Message: ")
            .append(error.getMessage() == null ? "No message" : error.getMessage())
            .append("\n");
        details.append("Cached profile: ")
            .append(cachedProfileFound ? "FOUND (not authorized for login)" : "NOT FOUND / unavailable");

        Throwable cause = error.getCause();
        int depth = 0;
        while (cause != null && cause != error && depth < 4) {
            details.append("\nCause ").append(depth + 1).append(": ")
                .append(cause.getClass().getName());
            if (cause.getMessage() != null) {
                details.append(" — ").append(cause.getMessage());
            }
            cause = cause.getCause();
            depth++;
        }

        String diagnostic = details.toString();
        android.util.Log.e("AYNA_FIRESTORE", diagnostic, error);

        if (statusText != null) {
            statusText.setTextColor(Color.rgb(180, 35, 35));
            statusText.setGravity(Gravity.CENTER);
            statusText.setTextIsSelectable(true);
            statusText.setText(diagnostic);
        }
        showMessage("Firestore error: " +
            (error instanceof FirebaseFirestoreException
                ? ((FirebaseFirestoreException) error).getCode().name()
                : error.getClass().getSimpleName()));
    }

    // Publish only non-sensitive profile fields for search and chat.
    private void syncPublicProfile(String userId, String name) {
        String safeName = name == null || name.trim().isEmpty()
                ? "AYNA User" : name.trim();

        Map<String, Object> publicProfile = new HashMap<>();
        publicProfile.put("uid", userId);
        publicProfile.put("name", safeName);
        publicProfile.put("nameLowercase", safeName.toLowerCase(java.util.Locale.ROOT));
        publicProfile.put("username", safeName);
        publicProfile.put("usernameLowercase", safeName.toLowerCase(java.util.Locale.ROOT));
        publicProfile.put("updatedAt", FieldValue.serverTimestamp());

        db.collection("publicProfiles")
                .document(userId)
                .set(publicProfile, SetOptions.merge())
                .addOnSuccessListener(unused -> openHome())
                .addOnFailureListener(error -> {
                    showMessage("Public profile sync failed: " + error.getMessage());
                    openHome();
                });
    }

    private void showProfileCompletion() {

        FirebaseUser currentUser = auth.getCurrentUser();

        if (currentUser == null) {
            return;
        }

        statusText.setText(
            "Complete your profile to continue"
        );

        loginCard.setVisibility(View.GONE);
        signupCard.setVisibility(View.VISIBLE);

        step1Layout.setVisibility(View.VISIBLE);
        step2Layout.setVisibility(View.GONE);
        step3Layout.setVisibility(View.GONE);

        stepTitleText.setText("Complete Your Profile");

        backStepButton.setVisibility(View.GONE);
        backToLoginButton.setVisibility(View.GONE);

        detachFromParent(nameField);
        detachFromParent(dobField);
        detachFromParent(countrySpinner);
        detachFromParent(countryField);
        detachFromParent(saveProfileButton);

        rebuildPhoneRow(false);

        step1Layout.removeAllViews();

        step1Layout.addView(nameField);
        step1Layout.addView(dobField);
        step1Layout.addView(countrySpinner);
        step1Layout.addView(countryField);
        step1Layout.addView(phoneRowLayout);
        step1Layout.addView(saveProfileButton);

        if (currentUser.getEmail() != null &&
                !currentUser.getEmail().isEmpty()) {
            emailField.setText(currentUser.getEmail());
        }

        if (currentUser.getPhoneNumber() != null &&
                !currentUser.getPhoneNumber().isEmpty()) {
            phoneField.setText(currentUser.getPhoneNumber());
        }

        nameField.setVisibility(View.VISIBLE);
        dobField.setVisibility(View.VISIBLE);
        countrySpinner.setVisibility(View.VISIBLE);
        countryField.setVisibility(View.VISIBLE);
        phoneRowLayout.setVisibility(View.VISIBLE);

        saveProfileButton.setVisibility(View.VISIBLE);
    }

    private void saveProfile() {

        FirebaseUser currentUser = auth.getCurrentUser();

        if (currentUser == null) {
            showMessage("Please login first");
            return;
        }

        String name =
            nameField.getText().toString().trim();

        String dob =
            dobField.getText().toString().trim();

        String country = getSelectedCountry();

        if (name.isEmpty()) {
            nameField.setError("Full name required");
            return;
        }

        if (dob.isEmpty()) {
            dobField.setError("Date of birth required");
            return;
        }

        if (country.isEmpty()) {
            countryField.setError("Country required");
            return;
        }

        String resolvedEmail = currentUser.getEmail();

        if (resolvedEmail == null ||
                resolvedEmail.isEmpty()) {
            resolvedEmail =
                emailField.getText().toString().trim();
        }

        String resolvedPhone = currentUser.getPhoneNumber();

        if (resolvedPhone == null ||
                resolvedPhone.isEmpty()) {
            resolvedPhone = "";
        }

        Map<String, Object> user = new HashMap<>();

        user.put("uid", currentUser.getUid());
        user.put("name", name);
        user.put("dateOfBirth", dob);
        user.put("country", country);
        user.put("email", resolvedEmail);
        user.put("phone", resolvedPhone);
        user.put("createdAt", FieldValue.serverTimestamp());

        saveProfileButton.setEnabled(false);

        db.collection("users")
            .document(currentUser.getUid())
            .set(user, SetOptions.merge())
            .addOnSuccessListener(unused -> {

                saveProfileButton.setEnabled(true);

                syncPublicProfile(currentUser.getUid(), name);
                showMessage("Profile saved successfully");
            })
            .addOnFailureListener(e -> {

                saveProfileButton.setEnabled(true);

                showMessage(
                    "Profile save failed: " + e.getMessage()
                );
            });
    }

    private void showMessage(String message) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show();
    }

    private void openHome() {

        Intent intent =
            new Intent(this, HomeActivity.class);

        startActivity(intent);
        finish();
    }
}
