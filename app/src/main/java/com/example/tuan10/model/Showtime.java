package com.example.tuan10.model;

public class Showtime {
    private String id;
    private String movieId;
    private String theaterId;
    private String theaterName;
    private long startTimeMillis;
    private long price;

    public Showtime() {
    }

    public Showtime(String id, String movieId, String theaterId, String theaterName, long startTimeMillis, long price) {
        this.id = id;
        this.movieId = movieId;
        this.theaterId = theaterId;
        this.theaterName = theaterName;
        this.startTimeMillis = startTimeMillis;
        this.price = price;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getMovieId() {
        return movieId;
    }

    public void setMovieId(String movieId) {
        this.movieId = movieId;
    }

    public String getTheaterId() {
        return theaterId;
    }

    public void setTheaterId(String theaterId) {
        this.theaterId = theaterId;
    }

    public String getTheaterName() {
        return theaterName;
    }

    public void setTheaterName(String theaterName) {
        this.theaterName = theaterName;
    }

    public long getStartTimeMillis() {
        return startTimeMillis;
    }

    public void setStartTimeMillis(long startTimeMillis) {
        this.startTimeMillis = startTimeMillis;
    }

    public long getPrice() {
        return price;
    }

    public void setPrice(long price) {
        this.price = price;
    }
}

