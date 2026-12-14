package ru.mipt.mediacms.content.podcast;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import ru.mipt.mediacms.common.BadRequestException;
import ru.mipt.mediacms.content.AbstractContentService;
import ru.mipt.mediacms.content.ContentType;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class PodcastService extends AbstractContentService<Podcast, PodcastRequest, PodcastResponse> {

    public PodcastService(PodcastRepository repository, ApplicationEventPublisher eventPublisher) {
        super(repository, eventPublisher);
    }

    @Override
    public ContentType type() {
        return ContentType.PODCAST;
    }

    @Override
    protected Podcast newEntity() {
        return new Podcast();
    }

    @Override
    protected void apply(PodcastRequest request, Podcast podcast) {
        List<EpisodeDto> episodes = request.episodes() == null ? List.of() : request.episodes();
        ensureUniqueNumbers(episodes);
        podcast.setTitle(request.title());
        podcast.setAudioUrl(request.audioUrl());
        podcast.getEpisodes().clear();
        episodes.stream()
                .sorted(Comparator.comparing(EpisodeDto::number))
                .map(EpisodeDto::toEntity)
                .forEach(podcast.getEpisodes()::add);
    }

    @Override
    protected PodcastResponse toResponse(Podcast podcast) {
        return PodcastResponse.from(podcast);
    }

    private void ensureUniqueNumbers(List<EpisodeDto> episodes) {
        Set<Integer> seen = new HashSet<>();
        for (EpisodeDto episode : episodes) {
            if (!seen.add(episode.number())) {
                throw new BadRequestException("Номер эпизода " + episode.number() + " повторяется");
            }
        }
    }
}
