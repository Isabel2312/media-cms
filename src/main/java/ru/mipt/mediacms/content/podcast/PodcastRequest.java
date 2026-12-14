package ru.mipt.mediacms.content.podcast;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PodcastRequest(
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 2048) @Pattern(regexp = "^https?://\\S+$", message = "должен быть http(s) URL") String audioUrl,
        @Size(max = 500) List<@NotNull @Valid EpisodeDto> episodes) {
}
