package com.example.tuan10.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.tuan10.R;
import com.facebook.AccessToken;
import com.facebook.CallbackManager;
import com.facebook.FacebookCallback;
import com.facebook.FacebookException;
import com.facebook.login.LoginManager;
import com.facebook.login.LoginResult;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FacebookAuthProvider;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class LoginFragment extends Fragment {

    public interface AuthCallback {
        void onAuthSuccess();
    }

    private TextInputEditText inputEmail;
    private TextInputEditText inputPassword;
    private MaterialButton buttonLogin;
    private MaterialButton buttonRegister;
    private MaterialButton buttonGoogle;
    private MaterialButton buttonFacebook;
    private MaterialButton buttonPickAvatar;
    private ImageView imageAvatarPreview;

    private CallbackManager callbackManager;
    private GoogleSignInClient googleSignInClient;
    private FirebaseAnalytics analytics;

    private Uri pendingAvatarUri;

    private final ActivityResultLauncher<String> avatarPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) {
                    return;
                }
                pendingAvatarUri = uri;
                imageAvatarPreview.setImageURI(uri);
                imageAvatarPreview.setVisibility(View.VISIBLE);
                if (FirebaseAuth.getInstance().getCurrentUser() != null) {
                    uploadAvatarAndSync(FirebaseAuth.getInstance().getCurrentUser());
                }
            });

    private final ActivityResultLauncher<Intent> googleLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != Activity.RESULT_OK || result.getData() == null) {
                    return;
                }
                try {
                    GoogleSignInAccount account = GoogleSignIn.getSignedInAccountFromIntent(result.getData())
                            .getResult(ApiException.class);
                    firebaseAuthWithGoogle(account);
                } catch (ApiException e) {
                    showError(e.getMessage());
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_login, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        inputEmail = view.findViewById(R.id.input_email);
        inputPassword = view.findViewById(R.id.input_password);
        buttonLogin = view.findViewById(R.id.button_login);
        buttonRegister = view.findViewById(R.id.button_register);
        buttonGoogle = view.findViewById(R.id.button_google);
        buttonFacebook = view.findViewById(R.id.button_facebook);
        buttonPickAvatar = view.findViewById(R.id.button_pick_avatar);
        imageAvatarPreview = view.findViewById(R.id.image_avatar_preview);

        if (!isFirebaseReady()) {
            setLoading(true);
            buttonPickAvatar.setEnabled(false);
            showError(getString(R.string.error_firebase_not_configured));
            return;
        }

        analytics = FirebaseAnalytics.getInstance(requireContext());

        initGoogle();
        initFacebook();

        buttonLogin.setOnClickListener(v -> signIn());
        buttonRegister.setOnClickListener(v -> register());
        buttonGoogle.setOnClickListener(v -> googleLauncher.launch(googleSignInClient.getSignInIntent()));
        buttonFacebook.setOnClickListener(v -> loginWithFacebook());
        buttonPickAvatar.setOnClickListener(v -> avatarPickerLauncher.launch("image/*"));
    }

    private void initGoogle() {
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestIdToken(getString(R.string.google_web_client_id))
                .build();
        googleSignInClient = GoogleSignIn.getClient(requireContext(), gso);
    }

    private void initFacebook() {
        callbackManager = CallbackManager.Factory.create();
        LoginManager.getInstance().registerCallback(callbackManager, new FacebookCallback<LoginResult>() {
            @Override
            public void onSuccess(LoginResult loginResult) {
                AccessToken token = loginResult.getAccessToken();
                signInWithCredential(FacebookAuthProvider.getCredential(token.getToken()), "facebook");
            }

            @Override
            public void onCancel() {
                Toast.makeText(requireContext(), R.string.login_cancelled, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(@NonNull FacebookException error) {
                showError(error.getMessage());
            }
        });
    }

    private void loginWithFacebook() {
        LoginManager.getInstance().logInWithReadPermissions(this, Arrays.asList("email", "public_profile"));
    }

    private void signIn() {
        String email = getText(inputEmail);
        String password = getText(inputPassword);

        if (!validate(email, password)) {
            return;
        }

        setLoading(true);
        FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    setLoading(false);
                    logAuthEvent("email_login");
                    syncUserData(result.getUser());
                    notifyAuthSuccess();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    showError(e.getMessage());
                });
    }

    private void register() {
        String email = getText(inputEmail);
        String password = getText(inputPassword);

        if (!validate(email, password)) {
            return;
        }

        setLoading(true);
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    setLoading(false);
                    logAuthEvent("email_register");
                    syncUserData(result.getUser());
                    notifyAuthSuccess();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    showError(e.getMessage());
                });
    }

    private boolean validate(String email, String password) {
        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            showError(getString(R.string.error_fill_credentials));
            return false;
        }
        if (password.length() < 6) {
            showError(getString(R.string.error_password_short));
            return false;
        }
        return true;
    }

    private String getText(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private void firebaseAuthWithGoogle(GoogleSignInAccount account) {
        if (account == null || account.getIdToken() == null || account.getIdToken().isEmpty()) {
            showError(getString(R.string.error_google_client_id));
            return;
        }
        signInWithCredential(GoogleAuthProvider.getCredential(account.getIdToken(), null), "google");
    }

    private void signInWithCredential(com.google.firebase.auth.AuthCredential credential, String provider) {
        setLoading(true);
        FirebaseAuth.getInstance().signInWithCredential(credential)
                .addOnSuccessListener(result -> {
                    setLoading(false);
                    logAuthEvent(provider);
                    syncUserData(result.getUser());
                    notifyAuthSuccess();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    showError(e.getMessage());
                });
    }

    private void syncUserData(FirebaseUser user) {
        if (user == null) {
            return;
        }

        try {
            FirebaseMessaging.getInstance().getToken().addOnSuccessListener(token -> {
                persistUserData(user, token);

                if (pendingAvatarUri != null) {
                    uploadAvatarAndSync(user);
                }
            }).addOnFailureListener(e -> {
                persistUserData(user, null);
                if (pendingAvatarUri != null) {
                    uploadAvatarAndSync(user);
                }
            });
        } catch (Exception ignored) {
            persistUserData(user, null);
            if (pendingAvatarUri != null) {
                uploadAvatarAndSync(user);
            }
        }
    }

    private void persistUserData(@NonNull FirebaseUser user, @Nullable String fcmToken) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("email", user.getEmail());
        payload.put("phone", user.getPhoneNumber());
        payload.put("name", user.getDisplayName());
        if (fcmToken != null && !fcmToken.isEmpty()) {
            payload.put("fcmToken", fcmToken);
        }
        payload.put("updatedAt", FieldValue.serverTimestamp());

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(user.getUid())
                .set(payload, SetOptions.merge());

        // Realtime Database la luong phu: neu chua cau hinh URL thi bo qua, khong lam crash app.
        try {
            FirebaseDatabase.getInstance()
                    .getReference("users")
                    .child(user.getUid())
                    .updateChildren(new HashMap<>(payload));
        } catch (Exception ignored) {
        }
    }

    private void uploadAvatarAndSync(FirebaseUser user) {
        if (user == null || pendingAvatarUri == null) {
            return;
        }

        if (imageAvatarPreview != null) {
            imageAvatarPreview.setVisibility(View.VISIBLE);
        }
        Toast.makeText(requireContext(), "Da tat Firebase Storage, avatar chi hien thi tren thiet bi nay.", Toast.LENGTH_SHORT).show();
        pendingAvatarUri = null;
    }

    private void notifyAuthSuccess() {
        if (getActivity() instanceof AuthCallback) {
            ((AuthCallback) getActivity()).onAuthSuccess();
        }
    }

    private void showError(String message) {
        Context context = getContext();
        if (context == null) {
            return;
        }
        Toast.makeText(context, message == null ? getString(R.string.error_unknown) : message, Toast.LENGTH_SHORT).show();
    }

    private void logAuthEvent(String method) {
        if (analytics == null) {
            return;
        }
        Bundle params = new Bundle();
        params.putString("method", method);
        analytics.logEvent("auth_success", params);
    }

    private boolean isFirebaseReady() {
        try {
            FirebaseApp.initializeApp(requireContext());
            return !FirebaseApp.getApps(requireContext()).isEmpty();
        } catch (Exception ignored) {
            return false;
        }
    }

    private void setLoading(boolean loading) {
        buttonLogin.setEnabled(!loading);
        buttonRegister.setEnabled(!loading);
        buttonGoogle.setEnabled(!loading);
        buttonFacebook.setEnabled(!loading);
        buttonPickAvatar.setEnabled(!loading);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (callbackManager != null) {
            callbackManager.onActivityResult(requestCode, resultCode, data);
        }
    }
}

