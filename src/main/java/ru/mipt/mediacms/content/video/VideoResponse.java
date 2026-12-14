package ru.mipt.mediacms.content.video;

import java.time.Instant;

public record VideoResponse(
        Long id,
        String title,
        String url,
        Integer durationSeconds,
        String createdBy,
        Instant createdAt,
        Instant updatedAt) {

    public static VideoResponse from(Video v) {
        return new VideoResponse(v.getId(), v.getTitle(), v.getUrl(), v.getDurationSeconds(),
                v.getCreatedBy(), v.getCreatedAt(), v.getUpdatedAt());
    }
}
