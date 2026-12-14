package ru.mipt.mediacms.content.video;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record VideoRequest(
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 2048) @Pattern(regexp = "^https?://\\S+$", message = "должен быть http(s) URL") String url,
        @NotNull @Positive Integer durationSeconds) {
}
