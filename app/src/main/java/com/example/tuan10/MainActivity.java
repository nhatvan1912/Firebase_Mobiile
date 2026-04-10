package com.example.tuan10;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.tuan10.notifications.NotificationHelper;
import com.example.tuan10.ui.BookingFragment;
import com.example.tuan10.ui.BookingSuccessFragment;
import com.example.tuan10.ui.LoginFragment;
import com.example.tuan10.ui.MovieListFragment;
import com.example.tuan10.ui.TicketListFragment;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.FirebaseApp;

import android.widget.Toast;

public class MainActivity extends AppCompatActivity implements
        LoginFragment.AuthCallback,
        MovieListFragment.MovieListCallback,
        BookingFragment.BookingCallback,
        BookingSuccessFragment.BookingSuccessCallback,
        TicketListFragment.TicketCallback {

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                // No-op. The app can still run without this permission on Android 13+.
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        NotificationHelper.createNotificationChannel(this);
        requestNotificationPermissionIfNeeded();

        if (savedInstanceState == null) {
            if (!isFirebaseReady()) {
                Toast.makeText(this, R.string.error_firebase_not_configured, Toast.LENGTH_LONG).show();
                openLogin();
                return;
            }
            if (FirebaseAuth.getInstance().getCurrentUser() == null) {
                openLogin();
            } else {
                openMovieList();
            }
        }
    }

    private boolean isFirebaseReady() {
        try {
            FirebaseApp.initializeApp(this);
            return !FirebaseApp.getApps(this).isEmpty();
        } catch (Exception ignored) {
            return false;
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
            return;
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            return;
        }
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
    }

    private void openLogin() {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, new LoginFragment())
                .commit();
    }

    private void openMovieList() {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, new MovieListFragment())
                .commit();
    }

    @Override
    public void onAuthSuccess() {
        openMovieList();
    }

    @Override
    public void onMovieSelected(String movieId, String movieTitle) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, BookingFragment.newInstance(movieId, movieTitle))
                .addToBackStack(null)
                .commit();
    }

    @Override
    public void onOpenTickets() {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, new TicketListFragment())
                .addToBackStack(null)
                .commit();
    }

    @Override
    public void onLogout() {
        FirebaseAuth.getInstance().signOut();
        getSupportFragmentManager().popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE);
        openLogin();
    }

    @Override
    public void onTicketBooked(String movieTitle,
                               String theaterName,
                               String seat,
                               long showtimeMillis,
                               long totalPrice,
                               String paymentStatus) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, BookingSuccessFragment.newInstance(
                        movieTitle,
                        theaterName,
                        seat,
                        showtimeMillis,
                        totalPrice,
                        paymentStatus
                ))
                .addToBackStack(null)
                .commit();
    }

    @Override
    public void onBackToMovies() {
        getSupportFragmentManager().popBackStack();
    }

    @Override
    public void onBackToMovieListFromSuccess() {
        getSupportFragmentManager().popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE);
        openMovieList();
    }
}