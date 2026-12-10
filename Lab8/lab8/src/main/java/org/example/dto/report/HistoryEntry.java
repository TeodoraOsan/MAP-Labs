package org.example.dto.report;

import org.example.domain.User;

import java.time.LocalDateTime;

/**
 * Represents a chronological activity entry (friendship created or friend request sent/received) for a user within a given time period.
 * @param type      the activity type (e.g., "FRIENDSHIP", "REQUEST SENT", "REQUEST RECEIVED")
 * @param otherUser the other user involved in the activity
 * @param status    the status of the request, or "ACCEPTED" for an established friendship
 * @param date      the timestamp when the event occurred
 */
public record HistoryEntry(String type, User otherUser, String status, LocalDateTime date) {
}
