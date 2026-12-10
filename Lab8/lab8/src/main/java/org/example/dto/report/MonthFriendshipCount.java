package org.example.dto.report;

import java.time.YearMonth;

/**
 * Represents the number of new friendships created during a specific calendar month.
 * @param month the year and month
 * @param count the number of friendships established in that month
 */
public record MonthFriendshipCount(YearMonth month, long count) {
}
