package com.example.tuan10.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tuan10.R;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SeatAdapter extends RecyclerView.Adapter<SeatAdapter.SeatViewHolder> {

    public interface OnSeatClickListener {
        void onSeatClick(String seatName, boolean isSelected);
    }

    private final List<String> allSeats = new ArrayList<>();
    private final Set<String> occupiedSeats = new HashSet<>();
    private final Set<String> selectedSeats = new HashSet<>();
    private final OnSeatClickListener listener;

    public SeatAdapter(OnSeatClickListener listener) {
        this.listener = listener;
        // Generate seats A1-A8 to E1-E8 (40 seats)
        char row = 'A';
        for (int i = 0; i < 5; i++) {
            for (int j = 1; j <= 8; j++) {
                allSeats.add(row + String.valueOf(j));
            }
            row++;
        }
    }

    public void setOccupiedSeats(Set<String> occupied) {
        this.occupiedSeats.clear();
        this.occupiedSeats.addAll(occupied);
        notifyDataSetChanged();
    }

    public Set<String> getSelectedSeats() {
        return selectedSeats;
    }

    @NonNull
    @Override
    public SeatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_seat, parent, false);
        return new SeatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SeatViewHolder holder, int position) {
        String seat = allSeats.get(position);
        holder.seatLabel.setText(seat);

        boolean isOccupied = occupiedSeats.contains(seat);
        boolean isSelected = selectedSeats.contains(seat);

        if (isOccupied) {
            holder.card.setCardBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.divider));
            holder.card.setAlpha(0.3f);
            holder.card.setEnabled(false);
        } else {
            holder.card.setAlpha(1.0f);
            holder.card.setEnabled(true);
            if (isSelected) {
                holder.card.setCardBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.primary));
                holder.card.setStrokeWidth(0);
            } else {
                holder.card.setCardBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.surface));
                holder.card.setStrokeWidth(2);
            }
        }

        holder.itemView.setOnClickListener(v -> {
            if (isOccupied) return;
            if (selectedSeats.contains(seat)) {
                selectedSeats.remove(seat);
            } else {
                selectedSeats.add(seat);
            }
            notifyItemChanged(position);
            listener.onSeatClick(seat, selectedSeats.contains(seat));
        });
    }

    @Override
    public int getItemCount() {
        return allSeats.size();
    }

    static class SeatViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView card;
        TextView seatLabel;

        SeatViewHolder(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.card_seat);
            seatLabel = itemView.findViewById(R.id.text_seat_label);
        }
    }
}
