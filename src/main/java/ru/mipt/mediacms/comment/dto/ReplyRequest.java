package ru.mipt.mediacms.comment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record ReplyRequest(
        @NotBlank @Size(max = 2000) String text,
        @Size(max = 20) Map<String, Object> metadata) {
}
