package com.campus.dish.dto;

import java.util.List;

public record AiStatusVO(
        boolean enabled,
        String provider,
        String name,
        String welcome,
        String model,
        boolean placeholder,
        List<String> quickQuestions
) {
}