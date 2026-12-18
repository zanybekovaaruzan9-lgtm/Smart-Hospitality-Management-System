
package model;

import java.time.LocalDateTime;

public class Review {

    private int reviewId;
    private Integer bookingId;
    private int roomId;
    private String guestName;
    private int rating;
    private String comment;
    private LocalDateTime createdAt;

    public Review(
            int reviewId,
            Integer bookingId,
            int roomId,
            String guestName,
            int rating,
            String comment,
            LocalDateTime createdAt) {

        this.reviewId = reviewId;
        this.bookingId = bookingId;
        this.roomId = roomId;
        this.guestName = guestName;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = createdAt;
    }

    public int getReviewId() {
        return reviewId;
    }

    public Integer getBookingId() {
        return bookingId;
    }

    public int getRoomId() {
        return roomId;
    }

    public String getGuestName() {
        return guestName;
    }

    public int getRating() {
        return rating;
    }

    public String getComment() {
        return comment;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public boolean isVerifiedGuest() {
        return bookingId != null;
    }
}
