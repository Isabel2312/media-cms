package ru.mipt.mediacms.content.podcast;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record EpisodeDto(
        @NotNull @Positive Integer number,
        @NotBlank @Size(max = 255) String title,
        @Positive Integer durationSeconds) {

    public static EpisodeDto from(Episode e) {
        return new EpisodeDto(e.getNumber(), e.getTitle(), e.getDurationSeconds());
    }

    public Episode toEntity() {
        return new Episode(number, title, durationSeconds);
    }
}
