package com.example.tuan10.ui;

import android.os.Bundle;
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
import com.example.tuan10.model.Movie;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class MovieListFragment extends Fragment {

    public interface MovieListCallback {
        void onMovieSelected(String movieId, String movieTitle);

        void onOpenTickets();

        void onLogout();
    }

    private final List<Movie> movies = new ArrayList<>();
    private MovieAdapter movieAdapter;
    private View progress;
    private TextView emptyView;
    private FirebaseAnalytics analytics;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_movie_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        RecyclerView recyclerView = view.findViewById(R.id.recycler_movies);
        progress = view.findViewById(R.id.progress_movies);
        emptyView = view.findViewById(R.id.text_empty_movies);
        TextView textGreeting = view.findViewById(R.id.text_greeting);
        analytics = FirebaseAnalytics.getInstance(requireContext());

        MaterialButton buttonTickets = view.findViewById(R.id.button_my_tickets);
        MaterialButton buttonLogout = view.findViewById(R.id.button_logout);

        String email = FirebaseAuth.getInstance().getCurrentUser() == null
                ? ""
                : FirebaseAuth.getInstance().getCurrentUser().getEmail();
        textGreeting.setText(getString(R.string.greeting_user, email));

        movieAdapter = new MovieAdapter(movie -> {
            Bundle params = new Bundle();
            params.putString("movie_id", movie.getId());
            params.putString("movie_title", movie.getTitle());
            analytics.logEvent("movie_selected", params);
            if (getActivity() instanceof MovieListCallback) {
                ((MovieListCallback) getActivity()).onMovieSelected(movie.getId(), movie.getTitle());
            }
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(movieAdapter);

        buttonTickets.setOnClickListener(v -> {
            if (getActivity() instanceof MovieListCallback) {
                ((MovieListCallback) getActivity()).onOpenTickets();
            }
        });

        buttonLogout.setOnClickListener(v -> {
            if (getActivity() instanceof MovieListCallback) {
                ((MovieListCallback) getActivity()).onLogout();
            }
        });

        fetchMovies();
    }

    private void fetchMovies() {
        setLoading(true);
        FirebaseFirestore.getInstance()
                .collection("movies")
                .orderBy("title")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    movies.clear();
                    for (com.google.firebase.firestore.QueryDocumentSnapshot snapshot : queryDocumentSnapshots) {
                        Movie movie = snapshot.toObject(Movie.class);
                        movie.setId(snapshot.getId());
                        movies.add(movie);
                    }
                    movieAdapter.submitList(movies);
                    Bundle params = new Bundle();
                    params.putInt("movie_count", movies.size());
                    analytics.logEvent("movie_list_viewed", params);
                    setLoading(false);
                    emptyView.setVisibility(movies.isEmpty() ? View.VISIBLE : View.GONE);
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(requireContext(), e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }


    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
