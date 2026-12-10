package org.example.dto.report;

import org.example.domain.User;

/**
 * Represents a user together with their total number of friends.
 * @param user        the user entity
 * @param friendCount the total number of friends the user has
 */
public record UserStat(User user, long friendCount) {
}
