package com.example.tuan10.ui;

import android.net.Uri;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.example.tuan10.R;
import com.example.tuan10.model.Movie;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MovieAdapter extends RecyclerView.Adapter<MovieAdapter.MovieViewHolder> {

    public interface OnMovieClickListener {
        void onMovieClick(Movie movie);
    }

    private final List<Movie> items = new ArrayList<>();
    private final OnMovieClickListener listener;

    public MovieAdapter(OnMovieClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Movie> movies) {
        items.clear();
        items.addAll(movies);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MovieViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_movie, parent, false);
        return new MovieViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MovieViewHolder holder, int position) {
        Movie movie = items.get(position);
        holder.title.setText(movie.getTitle());
        holder.meta.setText(movie.getGenre() + "  •  " + movie.getDuration());

        loadPoster(holder, movie);

        holder.bookButton.setOnClickListener(v -> listener.onMovieClick(movie));
    }

    private void loadPoster(@NonNull MovieViewHolder holder, @NonNull Movie movie) {
        int localPosterRes = getLocalPosterResId(holder, movie);
        if (localPosterRes != 0) {
            Glide.with(holder.itemView.getContext())
                    .load(localPosterRes)
                    .placeholder(R.drawable.bg_movie_placeholder)
                    .error(R.drawable.bg_movie_placeholder)
                    .transition(DrawableTransitionOptions.withCrossFade())
                    .into(holder.poster);
            return;
        }

        String posterUrl = movie.getPosterUrl() == null ? "" : movie.getPosterUrl().trim();
        if (TextUtils.isEmpty(posterUrl)) {
            posterUrl = getFallbackPoster(movie);
        }
        final String requestUrl = posterUrl;
        holder.poster.setTag(requestUrl);

        if (TextUtils.isEmpty(requestUrl)) {
            holder.poster.setImageResource(R.drawable.bg_movie_placeholder);
            return;
        }

        if (requestUrl.startsWith("gs://")) {
            String fallback = getFallbackPoster(movie);
            if (!TextUtils.isEmpty(fallback) && !fallback.equals(requestUrl)) {
                loadPosterUrl(holder, Uri.parse(fallback));
            } else {
                holder.poster.setImageResource(R.drawable.bg_movie_placeholder);
            }
            return;
        }

        loadPosterUrl(holder, Uri.parse(requestUrl));
    }

    private void loadPosterUrl(@NonNull MovieViewHolder holder, @NonNull Uri uri) {
        Glide.with(holder.itemView.getContext())
                .load(uri)
                .placeholder(R.drawable.bg_movie_placeholder)
                .error(R.drawable.bg_movie_placeholder)
                .transition(DrawableTransitionOptions.withCrossFade())
                .into(holder.poster);
    }

    private String getFallbackPoster(@NonNull Movie movie) {
        String movieId = movie.getId() == null ? "" : movie.getId().trim();
        if ("mv_1".equals(movieId)) {
            return "https://m.media-amazon.com/images/I/81ExhpBEbHL._AC_SY679_.jpg";
        }
        if ("mv_2".equals(movieId)) {
            return "https://m.media-amazon.com/images/I/71pLrWfR7kL._AC_SY679_.jpg";
        }
        if ("mv_3".equals(movieId)) {
            return "https://m.media-amazon.com/images/I/81YQJwY6A-L._AC_SY679_.jpg";
        }

        String lowerTitle = movie.getTitle() == null ? "" : movie.getTitle().toLowerCase(Locale.ROOT);
        if (lowerTitle.contains("endgame")) {
            return "https://m.media-amazon.com/images/I/81ExhpBEbHL._AC_SY679_.jpg";
        }
        if (lowerTitle.contains("batman")) {
            return "https://m.media-amazon.com/images/I/71pLrWfR7kL._AC_SY679_.jpg";
        }
        if (lowerTitle.contains("inside out")) {
            return "https://m.media-amazon.com/images/I/81YQJwY6A-L._AC_SY679_.jpg";
        }
        return "";
    }

    private int getLocalPosterResId(@NonNull MovieViewHolder holder, @NonNull Movie movie) {
        String movieId = movie.getId() == null ? "" : movie.getId().trim();
        if (!TextUtils.isEmpty(movieId)) {
            int idByMovieId = holder.itemView.getResources().getIdentifier(
                    "poster_" + movieId,
                    "drawable",
                    holder.itemView.getContext().getPackageName()
            );
            if (idByMovieId != 0) {
                return idByMovieId;
            }
        }

        String lowerTitle = movie.getTitle() == null ? "" : movie.getTitle().toLowerCase(Locale.ROOT);
        if (lowerTitle.contains("endgame")) {
            return R.drawable.poster_mv_1;
        }
        if (lowerTitle.contains("batman")) {
            return R.drawable.poster_mv_2;
        }
        if (lowerTitle.contains("inside out")) {
            return R.drawable.poster_mv_3;
        }
        return 0;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class MovieViewHolder extends RecyclerView.ViewHolder {
        TextView title;
        TextView meta;
        ImageView poster;
        MaterialButton bookButton;

        MovieViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.text_movie_title);
            meta = itemView.findViewById(R.id.text_movie_meta);
            poster = itemView.findViewById(R.id.image_poster);
            bookButton = itemView.findViewById(R.id.button_book_now);
        }
    }
}
