package com.example.tuan10.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.tuan10.R;
import com.example.tuan10.model.Ticket;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TicketAdapter extends RecyclerView.Adapter<TicketAdapter.TicketViewHolder> {
    private final List<Ticket> items = new ArrayList<>();
    private final DateFormat dateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, new Locale("vi", "VN"));

    public void submitList(List<Ticket> tickets) {
        items.clear();
        items.addAll(tickets);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public TicketViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_ticket, parent, false);
        return new TicketViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TicketViewHolder holder, int position) {
        Ticket ticket = items.get(position);
        holder.movieTitle.setText(ticket.getMovieTitle());
        holder.meta.setText(ticket.getTheaterName() + " • Ghế " + ticket.getSeat());
        holder.time.setText(dateFormat.format(new Date(ticket.getShowtimeMillis())));
        holder.total.setText(String.format(Locale.getDefault(), "%,d VND", ticket.getTotalPrice()));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class TicketViewHolder extends RecyclerView.ViewHolder {
        TextView movieTitle;
        TextView meta;
        TextView time;
        TextView total;

        TicketViewHolder(@NonNull View itemView) {
            super(itemView);
            movieTitle = itemView.findViewById(R.id.text_ticket_movie);
            meta = itemView.findViewById(R.id.text_ticket_meta);
            time = itemView.findViewById(R.id.text_ticket_time);
            total = itemView.findViewById(R.id.text_ticket_total);
        }
    }
}

