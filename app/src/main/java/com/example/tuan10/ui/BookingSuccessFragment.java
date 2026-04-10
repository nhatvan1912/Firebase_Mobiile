package com.example.tuan10.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.tuan10.R;
import com.google.android.material.button.MaterialButton;

import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

public class BookingSuccessFragment extends Fragment {

    public interface BookingSuccessCallback {
        void onBackToMovieListFromSuccess();
    }

    private static final String ARG_MOVIE_TITLE = "movie_title";
    private static final String ARG_THEATER_NAME = "theater_name";
    private static final String ARG_SEAT = "seat";
    private static final String ARG_SHOWTIME_MILLIS = "showtime_millis";
    private static final String ARG_TOTAL_PRICE = "total_price";
    private static final String ARG_PAYMENT_STATUS = "payment_status";

    public static BookingSuccessFragment newInstance(
            String movieTitle,
            String theaterName,
            String seat,
            long showtimeMillis,
            long totalPrice,
            String paymentStatus
    ) {
        BookingSuccessFragment fragment = new BookingSuccessFragment();
        Bundle args = new Bundle();
        args.putString(ARG_MOVIE_TITLE, movieTitle);
        args.putString(ARG_THEATER_NAME, theaterName);
        args.putString(ARG_SEAT, seat);
        args.putLong(ARG_SHOWTIME_MILLIS, showtimeMillis);
        args.putLong(ARG_TOTAL_PRICE, totalPrice);
        args.putString(ARG_PAYMENT_STATUS, paymentStatus);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_booking_success, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments() == null ? Bundle.EMPTY : getArguments();
        String movieTitle = args.getString(ARG_MOVIE_TITLE, "");
        String theaterName = args.getString(ARG_THEATER_NAME, "");
        String seat = args.getString(ARG_SEAT, "");
        long showtimeMillis = args.getLong(ARG_SHOWTIME_MILLIS, 0L);
        long totalPrice = args.getLong(ARG_TOTAL_PRICE, 0L);
        String paymentStatus = args.getString(ARG_PAYMENT_STATUS, "PAID");

        TextView textMovie = view.findViewById(R.id.text_success_movie);
        TextView textMeta = view.findViewById(R.id.text_success_meta);
        TextView textTotal = view.findViewById(R.id.text_success_total);
        TextView textPayment = view.findViewById(R.id.text_success_payment);
        MaterialButton buttonBack = view.findViewById(R.id.button_success_back);

        DateFormat dateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, new Locale("vi", "VN"));

        textMovie.setText(movieTitle);
        textMeta.setText(theaterName + " • Ghế " + seat + "\n" + dateFormat.format(new Date(showtimeMillis)));
        textTotal.setText(String.format(Locale.getDefault(), "%,d VND", totalPrice));
        textPayment.setText("Đã thanh toán: " + paymentStatus);

        buttonBack.setOnClickListener(v -> {
            if (getActivity() instanceof BookingSuccessCallback) {
                ((BookingSuccessCallback) getActivity()).onBackToMovieListFromSuccess();
            }
        });
    }
}

