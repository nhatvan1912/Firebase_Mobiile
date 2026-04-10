package com.example.tuan10.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tuan10.R;
import com.example.tuan10.model.Ticket;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class TicketListFragment extends Fragment {

    public interface TicketCallback {
        void onBackToMovies();
    }

    private final List<Ticket> tickets = new ArrayList<>();
    private TicketAdapter ticketAdapter;
    private TextView emptyView;
    private View progress;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_ticket_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView recyclerTickets = view.findViewById(R.id.recycler_tickets);
        MaterialButton buttonBack = view.findViewById(R.id.button_back_to_movies);
        emptyView = view.findViewById(R.id.text_empty_tickets);
        progress = view.findViewById(R.id.progress_tickets);

        ticketAdapter = new TicketAdapter();
        recyclerTickets.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerTickets.setAdapter(ticketAdapter);

        buttonBack.setOnClickListener(v -> {
            if (getActivity() instanceof TicketCallback) {
                ((TicketCallback) getActivity()).onBackToMovies();
            }
        });

        fetchTickets();
    }

    private void fetchTickets() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            setLoading(false);
            emptyView.setVisibility(View.VISIBLE);
            Toast.makeText(requireContext(), "Bạn chưa đăng nhập.", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);
        AtomicBoolean completed = new AtomicBoolean(false);
        Runnable timeoutRunnable = () -> {
            if (!completed.compareAndSet(false, true)) {
                return;
            }
            fetchTicketsFromRealtimeDb(user, "Kết nối Firestore chậm.", completed);
        };
        mainHandler.postDelayed(timeoutRunnable, 12000L);

        FirebaseFirestore.getInstance()
                .collection("tickets")
                .whereEqualTo("userId", user.getUid())
                .get()
                .addOnSuccessListener((QuerySnapshot queryDocumentSnapshots) -> {
                    if (!completed.compareAndSet(false, true)) {
                        return;
                    }
                    mainHandler.removeCallbacks(timeoutRunnable);
                    tickets.clear();
                    for (DocumentSnapshot snapshot : queryDocumentSnapshots.getDocuments()) {
                        Ticket ticket = snapshot.toObject(Ticket.class);
                        if (ticket == null) {
                            continue;
                        }
                        ticket.setId(snapshot.getId());
                        tickets.add(ticket);
                    }
                    Collections.sort(tickets, Comparator.comparingLong(Ticket::getShowtimeMillis));
                    ticketAdapter.submitList(tickets);
                    setLoading(false);
                    emptyView.setVisibility(tickets.isEmpty() ? View.VISIBLE : View.GONE);
                })
                .addOnFailureListener(e -> {
                    if (!completed.compareAndSet(false, true)) {
                        return;
                    }
                    mainHandler.removeCallbacks(timeoutRunnable);
                    fetchTicketsFromRealtimeDb(user, e.getMessage(), completed);
                });
    }

    private void fetchTicketsFromRealtimeDb(FirebaseUser user, String firestoreError, AtomicBoolean completed) {
        DatabaseReference ticketsRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(user.getUid())
                .child("tickets");

        Runnable rtdbTimeoutRunnable = () -> {
            completed.set(true);
            setLoading(false);
            emptyView.setVisibility(tickets.isEmpty() ? View.VISIBLE : View.GONE);
            Toast.makeText(requireContext(), "Không thể tải vé từ Realtime DB. Vui lòng thử lại.", Toast.LENGTH_SHORT).show();
        };
        mainHandler.postDelayed(rtdbTimeoutRunnable, 8000L);

        ticketsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                mainHandler.removeCallbacks(rtdbTimeoutRunnable);
                completed.set(true);
                tickets.clear();
                for (DataSnapshot ticketSnap : snapshot.getChildren()) {
                    Ticket ticket = ticketSnap.getValue(Ticket.class);
                    if (ticket == null) {
                        continue;
                    }
                    ticket.setId(ticketSnap.getKey());
                    tickets.add(ticket);
                }
                Collections.sort(tickets, Comparator.comparingLong(Ticket::getShowtimeMillis));
                ticketAdapter.submitList(tickets);
                setLoading(false);
                emptyView.setVisibility(tickets.isEmpty() ? View.VISIBLE : View.GONE);
                if (firestoreError != null && !firestoreError.isEmpty()) {
                    Toast.makeText(requireContext(), "Firestore lỗi, đang dùng dữ liệu Realtime DB.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                mainHandler.removeCallbacks(rtdbTimeoutRunnable);
                completed.set(true);
                setLoading(false);
                Toast.makeText(requireContext(), "Lỗi tải vé. Firestore: " + (firestoreError == null ? "unknown" : firestoreError) + " | Realtime DB: " + error.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        mainHandler.removeCallbacksAndMessages(null);
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}

