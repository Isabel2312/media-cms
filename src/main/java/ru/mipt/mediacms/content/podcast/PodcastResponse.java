package ru.mipt.mediacms.content.podcast;

import java.time.Instant;
import java.util.List;

public record PodcastResponse(
        Long id,
        String title,
        String audioUrl,
        List<EpisodeDto> episodes,
        String createdBy,
        Instant createdAt,
        Instant updatedAt) {

    public static PodcastResponse from(Podcast p) {
        List<EpisodeDto> episodes = p.getEpisodes().stream().map(EpisodeDto::from).toList();
        return new PodcastResponse(p.getId(), p.getTitle(), p.getAudioUrl(), episodes,
                p.getCreatedBy(), p.getCreatedAt(), p.getUpdatedAt());
    }
}
