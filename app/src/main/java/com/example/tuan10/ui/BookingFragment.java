package com.example.tuan10.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tuan10.R;
import com.example.tuan10.model.Showtime;
import com.example.tuan10.notifications.ReminderWorker;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

public class BookingFragment extends Fragment {

    public interface BookingCallback {
        void onTicketBooked(String movieTitle, String theaterName, String seat, long showtimeMillis, long totalPrice, String paymentStatus);
    }

    private static final String ARG_MOVIE_ID = "movie_id";
    private static final String ARG_MOVIE_TITLE = "movie_title";

    private final List<Showtime> showtimes = new ArrayList<>();
    private final List<String> showtimeLabels = new ArrayList<>();
    private ArrayAdapter<String> showtimeAdapter;
    private SeatAdapter seatAdapter;

    private String movieId;
    private String movieTitle;

    private Spinner spinnerShowtime;
    private TextView textSelectedSeats;
    private TextView textTotalPrice;
    private MaterialButton buttonBook;
    private FirebaseAnalytics analytics;
    private DatabaseReference currentSeatLocksRef;
    private ValueEventListener seatListener;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean bookingInProgress = false;

    private static final long BOOKING_TIMEOUT_MS = 15000L;
    private final Runnable bookingTimeoutRunnable = () -> {
        if (!bookingInProgress || getView() == null) {
            return;
        }
        setBookingInProgress(false);
        Toast.makeText(requireContext(), "Kết nối chậm. Vui lòng thử lại.", Toast.LENGTH_SHORT).show();
    };

    public static BookingFragment newInstance(String movieId, String movieTitle) {
        BookingFragment fragment = new BookingFragment();
        Bundle args = new Bundle();
        args.putString(ARG_MOVIE_ID, movieId);
        args.putString(ARG_MOVIE_TITLE, movieTitle);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_booking, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        movieId = getArguments() != null ? getArguments().getString(ARG_MOVIE_ID, "") : "";
        movieTitle = getArguments() != null ? getArguments().getString(ARG_MOVIE_TITLE, "") : "";
        analytics = FirebaseAnalytics.getInstance(requireContext());

        TextView textMovieTitle = view.findViewById(R.id.text_booking_movie_title);
        spinnerShowtime = view.findViewById(R.id.spinner_showtime);
        textSelectedSeats = view.findViewById(R.id.text_selected_seats);
        textTotalPrice = view.findViewById(R.id.text_total_price);
        buttonBook = view.findViewById(R.id.button_confirm_booking);
        RecyclerView recyclerSeats = view.findViewById(R.id.recycler_seats);

        textMovieTitle.setText(movieTitle);

        // Sử dụng layout tùy chỉnh để chữ hiển thị màu trắng rõ ràng trong Dark Mode
        showtimeAdapter = new ArrayAdapter<>(requireContext(), R.layout.spinner_item, showtimeLabels);
        showtimeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerShowtime.setAdapter(showtimeAdapter);

        seatAdapter = new SeatAdapter((seatName, isSelected) -> updateUI());
        recyclerSeats.setLayoutManager(new GridLayoutManager(requireContext(), 8));
        recyclerSeats.setAdapter(seatAdapter);

        spinnerShowtime.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < showtimes.size()) {
                    listenToSeatLocks(showtimes.get(position).getId());
                }
                updateUI();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        buttonBook.setOnClickListener(v -> bookTicket());

        fetchShowtimes();
    }

    private void listenToSeatLocks(String showtimeId) {
        if (currentSeatLocksRef != null && seatListener != null) {
            currentSeatLocksRef.removeEventListener(seatListener);
        }

        currentSeatLocksRef = FirebaseDatabase.getInstance().getReference("seatLocks").child(showtimeId);
        seatListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Set<String> occupied = new HashSet<>();
                for (DataSnapshot seatSnap : snapshot.getChildren()) {
                    occupied.add(seatSnap.getKey());
                }
                seatAdapter.setOccupiedSeats(occupied);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        currentSeatLocksRef.addValueEventListener(seatListener);
    }

    private void updateUI() {
        if (bookingInProgress) {
            buttonBook.setEnabled(false);
            buttonBook.setAlpha(0.7f);
            return;
        }

        Set<String> selected = seatAdapter.getSelectedSeats();
        int position = spinnerShowtime.getSelectedItemPosition();

        if (position < 0 || position >= showtimes.size()) {
            textSelectedSeats.setText("Chưa chọn");
            textTotalPrice.setText("0 VND");
            buttonBook.setEnabled(false);
            buttonBook.setAlpha(0.5f);
            return;
        }

        if (selected.isEmpty()) {
            textSelectedSeats.setText("Chưa chọn");
            textTotalPrice.setText("0 VND");
            buttonBook.setEnabled(false);
            buttonBook.setAlpha(0.5f);
            return;
        }

        buttonBook.setEnabled(true);
        buttonBook.setAlpha(1.0f);

        StringBuilder sb = new StringBuilder();
        for (String s : selected) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(s);
        }
        textSelectedSeats.setText(sb.toString());

        Showtime selectedShowtime = showtimes.get(position);
        long total = (long) selected.size() * selectedShowtime.getPrice();
        textTotalPrice.setText(String.format(Locale.getDefault(), "%,d VND", total));
    }

    private void fetchShowtimes() {
        FirebaseFirestore.getInstance()
                .collection("showtimes")
                .whereEqualTo("movieId", movieId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    showtimes.clear();
                    showtimeLabels.clear();
                    DateFormat format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, new Locale("vi", "VN"));

                    for (com.google.firebase.firestore.QueryDocumentSnapshot snapshot : queryDocumentSnapshots) {
                        Showtime showtime = snapshot.toObject(Showtime.class);
                        showtime.setId(snapshot.getId());
                        showtimes.add(showtime);
                        String label = format.format(new Date(showtime.getStartTimeMillis())) + " - " + showtime.getTheaterName();
                        showtimeLabels.add(label);
                    }
                    
                    if (showtimes.isEmpty()) {
                        showtimeLabels.add("Chưa có suất chiếu hôm nay");
                        buttonBook.setEnabled(false);
                    }
                    
                    showtimeAdapter.notifyDataSetChanged();
                    updateUI();
                })
                .addOnFailureListener(e -> Toast.makeText(requireContext(), "Lỗi tải dữ liệu", Toast.LENGTH_SHORT).show());
    }

    private void bookTicket() {
        if (bookingInProgress) {
            return;
        }

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        Set<String> selected = seatAdapter.getSelectedSeats();

        if (user == null || selected.isEmpty() || showtimes.isEmpty()) {
            Toast.makeText(requireContext(), "Vui lòng đăng nhập và chọn ghế.", Toast.LENGTH_SHORT).show();
            return;
        }

        int selectedPosition = spinnerShowtime.getSelectedItemPosition();
        if (selectedPosition < 0 || selectedPosition >= showtimes.size()) {
            Toast.makeText(requireContext(), "Vui lòng chọn suất chiếu hợp lệ", Toast.LENGTH_SHORT).show();
            return;
        }

        Showtime showtime = showtimes.get(selectedPosition);
        long totalPrice = (long) selected.size() * showtime.getPrice();
        setBookingInProgress(true);

        createTicket(showtime, selected, user, totalPrice);
    }

    private void createTicket(Showtime showtime, Set<String> selected, FirebaseUser user, long totalPrice) {
        Map<String, Object> ticket = new HashMap<>();
        ticket.put("userId", user.getUid());
        ticket.put("movieTitle", movieTitle);
        ticket.put("movieId", movieId);
        ticket.put("theaterName", showtime.getTheaterName());
        ticket.put("showtimeMillis", showtime.getStartTimeMillis());
        ticket.put("showtimeId", showtime.getId());
        ticket.put("seat", textSelectedSeats.getText().toString());
        ticket.put("quantity", selected.size());
        ticket.put("totalPrice", totalPrice);
        ticket.put("paymentStatus", "PAID");
        ticket.put("paidAtMillis", System.currentTimeMillis());
        ticket.put("createdAtMillis", System.currentTimeMillis());

        FirebaseFirestore.getInstance().collection("tickets").add(ticket).addOnSuccessListener(doc -> {
            onTicketPersistedSuccess(doc.getId(), user.getUid(), showtime, selected, totalPrice);
        }).addOnFailureListener(e -> {
            saveTicketToRealtimeFallback(ticket, user.getUid(), showtime, selected, totalPrice, e.getMessage());
        });
    }

    private void saveTicketToRealtimeFallback(Map<String, Object> ticket,
                                              String userId,
                                              Showtime showtime,
                                              Set<String> selected,
                                              long totalPrice,
                                              String firestoreErrorMessage) {
        DatabaseReference userTicketsRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(userId)
                .child("tickets")
                .push();

        userTicketsRef.setValue(ticket).addOnSuccessListener(unused -> {
            String ticketId = userTicketsRef.getKey() == null ? "" : userTicketsRef.getKey();
            Toast.makeText(requireContext(), "Firestore lỗi, đã lưu vé vào Realtime DB.", Toast.LENGTH_SHORT).show();
            onTicketPersistedSuccess(ticketId, userId, showtime, selected, totalPrice);
        }).addOnFailureListener(dbError -> {
            setBookingInProgress(false);
            String dbMessage = dbError.getMessage() == null ? "unknown" : dbError.getMessage();
            String fsMessage = firestoreErrorMessage == null ? "unknown" : firestoreErrorMessage;
            Toast.makeText(requireContext(), "Không lưu được vé. Firestore: " + fsMessage + " | Realtime DB: " + dbMessage, Toast.LENGTH_LONG).show();
        });
    }

    private void onTicketPersistedSuccess(String ticketId,
                                          String userId,
                                          Showtime showtime,
                                          Set<String> selected,
                                          long totalPrice) {
        setBookingInProgress(false);
        lockSeatsBestEffort(showtime.getId(), selected, userId);
        Toast.makeText(requireContext(), "Đặt vé thành công!", Toast.LENGTH_LONG).show();

        ReminderWorker.schedule(requireContext(), ticketId, movieTitle, showtime.getTheaterName(), showtime.getStartTimeMillis());

        if (getActivity() instanceof BookingCallback) {
            ((BookingCallback) getActivity()).onTicketBooked(
                    movieTitle,
                    showtime.getTheaterName(),
                    textSelectedSeats.getText().toString(),
                    showtime.getStartTimeMillis(),
                    totalPrice,
                    "PAID"
            );
        }
    }

    private void lockSeatsBestEffort(String showtimeId, Set<String> selectedSeats, String userId) {
        DatabaseReference locksRef = FirebaseDatabase.getInstance().getReference("seatLocks").child(showtimeId);
        Map<String, Object> locks = new HashMap<>();
        for (String seat : selectedSeats) {
            locks.put(seat, userId);
        }

        AtomicBoolean done = new AtomicBoolean(false);
        Runnable fallback = () -> {
            if (!done.compareAndSet(false, true) || getView() == null) {
                return;
            }
            Toast.makeText(requireContext(), "Đã lưu vé, nhưng chưa đồng bộ ghế ngay.", Toast.LENGTH_SHORT).show();
        };

        mainHandler.postDelayed(fallback, 6000L);
        locksRef.updateChildren(locks).addOnCompleteListener(task -> {
            if (!done.compareAndSet(false, true)) {
                return;
            }
            mainHandler.removeCallbacks(fallback);
            if (!task.isSuccessful() && getView() != null) {
                Toast.makeText(requireContext(), "Đã lưu vé, nhưng ghế chưa khóa: " + (task.getException() != null ? task.getException().getMessage() : "unknown"), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setBookingInProgress(boolean inProgress) {
        bookingInProgress = inProgress;
        if (buttonBook == null) {
            return;
        }

        if (inProgress) {
            buttonBook.setEnabled(false);
            buttonBook.setAlpha(0.7f);
            buttonBook.setText(R.string.booking_processing);
            mainHandler.removeCallbacks(bookingTimeoutRunnable);
            mainHandler.postDelayed(bookingTimeoutRunnable, BOOKING_TIMEOUT_MS);
        } else {
            mainHandler.removeCallbacks(bookingTimeoutRunnable);
            buttonBook.setText(R.string.confirm_booking);
            updateUI();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        mainHandler.removeCallbacks(bookingTimeoutRunnable);
        if (currentSeatLocksRef != null && seatListener != null) {
            currentSeatLocksRef.removeEventListener(seatListener);
        }
    }
}
