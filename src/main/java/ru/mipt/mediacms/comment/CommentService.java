package ru.mipt.mediacms.comment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import ru.mipt.mediacms.comment.dto.CommentRequest;
import ru.mipt.mediacms.comment.dto.ReplyRequest;
import ru.mipt.mediacms.common.NotFoundException;
import ru.mipt.mediacms.content.AbstractContentService;
import ru.mipt.mediacms.content.ContentDeletedEvent;
import ru.mipt.mediacms.content.ContentType;
import ru.mipt.mediacms.security.CurrentUser;

import java.time.Clock;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final MongoTemplate mongoTemplate;
    private final Clock clock;
    private final Map<ContentType, AbstractContentService<?, ?, ?>> contentServices = new EnumMap<>(ContentType.class);

    public CommentService(CommentRepository commentRepository,
                          MongoTemplate mongoTemplate,
                          Clock clock,
                          List<AbstractContentService<?, ?, ?>> contentServices) {
        this.commentRepository = commentRepository;
        this.mongoTemplate = mongoTemplate;
        this.clock = clock;
        contentServices.forEach(s -> this.contentServices.put(s.type(), s));
    }

    public Comment create(CommentRequest request, CurrentUser user) {
        ensureContentExists(request.contentType(), request.contentId());
        Comment comment = new Comment(request.contentType(), request.contentId(), user.username(),
                request.text(), clock.instant(), request.metadata());
        return commentRepository.save(comment);
    }

    public Comment reply(String commentId, ReplyRequest request, CurrentUser user) {
        Map<String, Object> metadata = request.metadata() == null ? new HashMap<>() : new HashMap<>(request.metadata());
        Reply reply = new Reply(UUID.randomUUID().toString(), user.username(), request.text(), clock.instant(), metadata);
        Comment updated = mongoTemplate.findAndModify(
                Query.query(Criteria.where("_id").is(commentId)),
                new Update().push("replies", reply),
                FindAndModifyOptions.options().returnNew(true),
                Comment.class);
        if (updated == null) {
            throw notFound(commentId);
        }
        return updated;
    }

    public Page<Comment> findByContent(ContentType type, Long contentId, Pageable pageable) {
        return commentRepository.findByContentTypeAndContentId(type, contentId, pageable);
    }

    public Page<Comment> findThreadsWithAuthor(String author, Pageable pageable) {
        return commentRepository.findThreadsWithAuthor(author, pageable);
    }

    public void delete(String commentId, CurrentUser user) {
        Comment comment = commentRepository.findById(commentId).orElseThrow(() -> notFound(commentId));
        if (!user.canModify(comment.getAuthor())) {
            throw new AccessDeniedException("Удалить комментарий может только его автор или администратор");
        }
        commentRepository.delete(comment);
    }

    @TransactionalEventListener
    public void onContentDeleted(ContentDeletedEvent event) {
        commentRepository.deleteByContentTypeAndContentId(event.type(), event.id());
    }

    private void ensureContentExists(ContentType type, Long contentId) {
        AbstractContentService<?, ?, ?> service = contentServices.get(type);
        if (service == null || !service.exists(contentId)) {
            throw new NotFoundException("Контент " + type + " с id=" + contentId + " не найден");
        }
    }

    private NotFoundException notFound(String commentId) {
        return new NotFoundException("Комментарий с id=" + commentId + " не найден");
    }
}
