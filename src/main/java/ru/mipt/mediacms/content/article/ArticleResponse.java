package ru.mipt.mediacms.content.article;

import java.time.Instant;
import java.time.LocalDate;

public record ArticleResponse(
        Long id,
        String title,
        String text,
        String author,
        LocalDate publishedAt,
        String createdBy,
        Instant createdAt,
        Instant updatedAt) {

    public static ArticleResponse from(Article a) {
        return new ArticleResponse(a.getId(), a.getTitle(), a.getText(), a.getAuthor(), a.getPublishedAt(),
                a.getCreatedBy(), a.getCreatedAt(), a.getUpdatedAt());
    }
}
