package ru.mipt.mediacms.comment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import ru.mipt.mediacms.content.ContentType;

import java.util.Map;

public record CommentRequest(
        @NotNull ContentType contentType,
        @NotNull @Positive Long contentId,
        @NotBlank @Size(max = 2000) String text,
        @Size(max = 20) Map<String, Object> metadata) {
}
