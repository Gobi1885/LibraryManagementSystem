package com.wyntrix.library.dto;

import com.wyntrix.library.domain.User;

import java.time.LocalDate;

public record UserResponse(
        Long id,
        String name,
        String email,
        String phone,
        String role,
        LocalDate joinedOn,
        long activeLoans) {

    public static UserResponse from(User user, long activeLoans) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole() == null ? "MEMBER" : user.getRole().name(),
                user.getJoinedOn(),
                activeLoans);
    }
}
