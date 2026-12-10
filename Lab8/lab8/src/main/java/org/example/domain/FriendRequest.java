package org.example.domain;

import java.time.LocalDateTime;

/**
 * Represents a friend request sent from one user to another.
 */
public class FriendRequest extends Entity<Long>{
    private final Long from;
    private final Long to;
    private FriendRequestStatus status;
    private final LocalDateTime date;

    /**
     * Creates a new pending friend request with the current timestamp.
     * @param from the ID of the sender user
     * @param to   the ID of the receiver user
     */
    public FriendRequest(Long from, Long to) {
        this(from, to, FriendRequestStatus.PENDING, LocalDateTime.now());
    }

    /**
     * Creates a friend request with all fields specified.
     * @param from   the ID of the sender user
     * @param to     the ID of the receiver user
     * @param status the current status of the request
     * @param date   the timestamp when the request was created
     */
    public FriendRequest(Long from, Long to, FriendRequestStatus status, LocalDateTime date) {
        this.from = from;
        this.to = to;
        this.status = status;
        this.date = date;
    }

    /**
     * Returns the ID of the user who sent the request.
     * @return the sender's user ID
     */
    public Long getFrom() {
        return from;
    }

    /**
     * Returns the ID of the user who received the request.
     * @return the receiver's user ID
     */
    public Long getTo() {
        return to;
    }

    /**
     * Returns the current status of the friend request.
     * @return the request status
     */
    public FriendRequestStatus getStatus() {
        return status;
    }

    /**
     * Updates the status of the friend request.
     * @param status the new status
     */
    public void setStatus(FriendRequestStatus status) {
        this.status = status;
    }

    /**
     * Returns the date and time when the friend request was created.
     * @return the creation timestamp
     */
    public LocalDateTime getDate() {
        return date;
    }

    @Override
    public String toString() {
        return "FriendRequest{" +
                "id=" + getId() +
                ", from=" + from +
                ", to=" + to +
                ", status=" + status +
                ", date=" + date +
                '}';
    }
}
