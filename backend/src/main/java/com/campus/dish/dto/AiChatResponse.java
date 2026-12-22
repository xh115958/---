package com.campus.dish.dto;

import java.time.LocalDateTime;

public record AiChatResponse(
        String reply,
        String sessionId,
        String provider,
        boolean placeholder,
        LocalDateTime time
) {
}