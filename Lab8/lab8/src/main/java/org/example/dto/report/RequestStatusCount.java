package org.example.dto.report;

import org.example.domain.FriendRequestStatus;

/**
 * Represents the count of friend requests associated with a specific status.
 * @param status the friend request status
 * @param count  the number of requests having this status
 */
public record RequestStatusCount(FriendRequestStatus status, long count) {
}
