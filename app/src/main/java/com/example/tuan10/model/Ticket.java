package com.example.tuan10.model;

public class Ticket {
    private String id;
    private String userId;
    private String movieId;
    private String movieTitle;
    private String showtimeId;
    private String theaterName;
    private long showtimeMillis;
    private String seat;
    private int quantity;
    private long totalPrice;
    private long createdAtMillis;

    public Ticket() {
    }

    public Ticket(String id, String userId, String movieId, String movieTitle, String showtimeId,
                  String theaterName, long showtimeMillis, String seat, int quantity,
                  long totalPrice, long createdAtMillis) {
        this.id = id;
        this.userId = userId;
        this.movieId = movieId;
        this.movieTitle = movieTitle;
        this.showtimeId = showtimeId;
        this.theaterName = theaterName;
        this.showtimeMillis = showtimeMillis;
        this.seat = seat;
        this.quantity = quantity;
        this.totalPrice = totalPrice;
        this.createdAtMillis = createdAtMillis;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getMovieId() {
        return movieId;
    }

    public void setMovieId(String movieId) {
        this.movieId = movieId;
    }

    public String getMovieTitle() {
        return movieTitle;
    }

    public void setMovieTitle(String movieTitle) {
        this.movieTitle = movieTitle;
    }

    public String getShowtimeId() {
        return showtimeId;
    }

    public void setShowtimeId(String showtimeId) {
        this.showtimeId = showtimeId;
    }

    public String getTheaterName() {
        return theaterName;
    }

    public void setTheaterName(String theaterName) {
        this.theaterName = theaterName;
    }

    public long getShowtimeMillis() {
        return showtimeMillis;
    }

    public void setShowtimeMillis(long showtimeMillis) {
        this.showtimeMillis = showtimeMillis;
    }

    public String getSeat() {
        return seat;
    }

    public void setSeat(String seat) {
        this.seat = seat;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public long getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(long totalPrice) {
        this.totalPrice = totalPrice;
    }

    public long getCreatedAtMillis() {
        return createdAtMillis;
    }

    public void setCreatedAtMillis(long createdAtMillis) {
        this.createdAtMillis = createdAtMillis;
    }
}

