package ru.mipt.mediacms.content.video;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import ru.mipt.mediacms.content.AbstractContentService;
import ru.mipt.mediacms.content.ContentType;

@Service
public class VideoService extends AbstractContentService<Video, VideoRequest, VideoResponse> {

    public VideoService(VideoRepository repository, ApplicationEventPublisher eventPublisher) {
        super(repository, eventPublisher);
    }

    @Override
    public ContentType type() {
        return ContentType.VIDEO;
    }

    @Override
    protected Video newEntity() {
        return new Video();
    }

    @Override
    protected void apply(VideoRequest request, Video video) {
        video.setTitle(request.title());
        video.setUrl(request.url());
        video.setDurationSeconds(request.durationSeconds());
    }

    @Override
    protected VideoResponse toResponse(Video video) {
        return VideoResponse.from(video);
    }
}
