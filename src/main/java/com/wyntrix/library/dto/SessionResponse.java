package com.wyntrix.library.dto;

/** Who is signed in at the desk, as the browser needs to know. */
public record SessionResponse(String username, String role) {
}
