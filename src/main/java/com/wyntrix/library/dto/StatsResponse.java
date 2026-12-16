package com.wyntrix.library.dto;

public record StatsResponse(
        long totalTitles,
        long totalCopies,
        long availableCopies,
        long totalUsers,
        long activeLoans,
        long overdueLoans,
        long returnedLoans) {
}
