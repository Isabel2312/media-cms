package ru.mipt.mediacms.auth.dto;

import java.util.List;

public record MeResponse(String username, List<String> roles) {
}
