package ru.mipt.mediacms.content.article;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ArticleRequest(
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 100_000) String text,
        @NotBlank @Size(max = 100) String author,
        @NotNull LocalDate publishedAt) {
}
