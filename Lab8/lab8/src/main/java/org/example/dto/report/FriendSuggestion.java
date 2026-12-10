package org.example.dto.report;

import org.example.domain.User;

/**
 * Represents a friend suggestion along with the number of mutual friends.
 * @param suggestedUser      the user suggested as a potential friend
 * @param mutualFriendsCount the number of mutual friends shared with the current user
 */
public record FriendSuggestion(User suggestedUser, long mutualFriendsCount) {
}
