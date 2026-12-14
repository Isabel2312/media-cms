package ru.mipt.mediacms.content.article;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import ru.mipt.mediacms.content.AbstractContentService;
import ru.mipt.mediacms.content.ContentType;

@Service
public class ArticleService extends AbstractContentService<Article, ArticleRequest, ArticleResponse> {

    public ArticleService(ArticleRepository repository, ApplicationEventPublisher eventPublisher) {
        super(repository, eventPublisher);
    }

    @Override
    public ContentType type() {
        return ContentType.ARTICLE;
    }

    @Override
    protected Article newEntity() {
        return new Article();
    }

    @Override
    protected void apply(ArticleRequest request, Article article) {
        article.setTitle(request.title());
        article.setText(request.text());
        article.setAuthor(request.author());
        article.setPublishedAt(request.publishedAt());
    }

    @Override
    protected ArticleResponse toResponse(Article article) {
        return ArticleResponse.from(article);
    }
}
