package ru.mipt.mediacms.comment;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.access.AccessDeniedException;
import ru.mipt.mediacms.comment.dto.CommentRequest;
import ru.mipt.mediacms.comment.dto.ReplyRequest;
import ru.mipt.mediacms.common.NotFoundException;
import ru.mipt.mediacms.content.ContentDeletedEvent;
import ru.mipt.mediacms.content.ContentType;
import ru.mipt.mediacms.content.article.ArticleService;
import ru.mipt.mediacms.security.CurrentUser;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    private static final Instant NOW = Instant.parse("2025-12-14T10:00:00Z");
    private static final CurrentUser ALICE = new CurrentUser("alice", false);
    private static final CurrentUser BOB = new CurrentUser("bob", false);
    private static final CurrentUser ADMIN = new CurrentUser("admin", true);

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private MongoTemplate mongoTemplate;

    @Mock
    private ArticleService articleService;

    private CommentService commentService;

    @BeforeEach
    void setUp() {
        when(articleService.type()).thenReturn(ContentType.ARTICLE);
        commentService = new CommentService(commentRepository, mongoTemplate,
                Clock.fixed(NOW, ZoneOffset.UTC), List.of(articleService));
    }

    @Test
    void createSavesCommentForExistingContent() {
        when(articleService.exists(7L)).thenReturn(true);
        when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> inv.getArgument(0));

        Comment result = commentService.create(
                new CommentRequest(ContentType.ARTICLE, 7L, "Nice article", Map.of("device", "mobile")), ALICE);

        assertThat(result.getAuthor()).isEqualTo("alice");
        assertThat(result.getContentId()).isEqualTo(7L);
        assertThat(result.getCreatedAt()).isEqualTo(NOW);
        assertThat(result.getMetadata()).containsEntry("device", "mobile");
        assertThat(result.getReplies()).isEmpty();
    }

    @Test
    void createWithoutMetadataUsesEmptyMap() {
        when(articleService.exists(7L)).thenReturn(true);
        when(commentRepository.save(any(Comment.class))).thenAnswer(inv -> inv.getArgument(0));

        Comment result = commentService.create(new CommentRequest(ContentType.ARTICLE, 7L, "Hi", null), ALICE);

        assertThat(result.getMetadata()).isEmpty();
    }

    @Test
    void createFailsWhenContentIsMissing() {
        when(articleService.exists(99L)).thenReturn(false);

        assertThatThrownBy(() -> commentService.create(
                new CommentRequest(ContentType.ARTICLE, 99L, "text", null), ALICE))
                .isInstanceOf(NotFoundException.class);
        verify(commentRepository, never()).save(any());
    }

    @Test
    void createFailsForUnknownContentType() {
        assertThatThrownBy(() -> commentService.create(
                new CommentRequest(ContentType.VIDEO, 1L, "text", null), ALICE))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void replyPushesNestedReply() {
        Comment updated = new Comment(ContentType.ARTICLE, 7L, "alice", "Nice", NOW, null);
        when(mongoTemplate.findAndModify(any(Query.class), any(Update.class), any(FindAndModifyOptions.class),
                eq(Comment.class))).thenReturn(updated);

        Comment result = commentService.reply("c1", new ReplyRequest("Thanks", Map.of("quote", true)), BOB);

        assertThat(result).isSameAs(updated);
        ArgumentCaptor<Update> update = ArgumentCaptor.forClass(Update.class);
        verify(mongoTemplate).findAndModify(any(Query.class), update.capture(), any(FindAndModifyOptions.class),
                eq(Comment.class));
        Reply pushed = (Reply) update.getValue().getUpdateObject().get("$push", org.bson.Document.class).get("replies");
        assertThat(pushed.getAuthor()).isEqualTo("bob");
        assertThat(pushed.getText()).isEqualTo("Thanks");
        assertThat(pushed.getCreatedAt()).isEqualTo(NOW);
        assertThat(pushed.getId()).isNotBlank();
        assertThat(pushed.getMetadata()).containsEntry("quote", true);
    }

    @Test
    void replyFailsWhenCommentIsMissing() {
        when(mongoTemplate.findAndModify(any(Query.class), any(Update.class), any(FindAndModifyOptions.class),
                eq(Comment.class))).thenReturn(null);

        assertThatThrownBy(() -> commentService.reply("missing", new ReplyRequest("text", null), BOB))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void findMethodsDelegateToRepository() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Comment> page = new PageImpl<>(List.of());
        when(commentRepository.findByContentTypeAndContentId(ContentType.ARTICLE, 7L, pageable)).thenReturn(page);
        when(commentRepository.findThreadsWithAuthor("bob", pageable)).thenReturn(page);

        assertThat(commentService.findByContent(ContentType.ARTICLE, 7L, pageable)).isSameAs(page);
        assertThat(commentService.findThreadsWithAuthor("bob", pageable)).isSameAs(page);
    }

    @Test
    void authorCanDeleteOwnComment() {
        Comment comment = new Comment(ContentType.ARTICLE, 7L, "alice", "Nice", NOW, null);
        when(commentRepository.findById("c1")).thenReturn(Optional.of(comment));

        commentService.delete("c1", ALICE);

        verify(commentRepository).delete(comment);
    }

    @Test
    void adminCanDeleteAnyComment() {
        Comment comment = new Comment(ContentType.ARTICLE, 7L, "alice", "Nice", NOW, null);
        when(commentRepository.findById("c1")).thenReturn(Optional.of(comment));

        commentService.delete("c1", ADMIN);

        verify(commentRepository).delete(comment);
    }

    @Test
    void strangerCannotDeleteComment() {
        Comment comment = new Comment(ContentType.ARTICLE, 7L, "alice", "Nice", NOW, null);
        when(commentRepository.findById("c1")).thenReturn(Optional.of(comment));

        assertThatThrownBy(() -> commentService.delete("c1", BOB)).isInstanceOf(AccessDeniedException.class);
        verify(commentRepository, never()).delete(any());
    }

    @Test
    void deleteFailsWhenCommentIsMissing() {
        when(commentRepository.findById("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentService.delete("missing", ADMIN)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void commentsAreRemovedWhenContentIsDeleted() {
        commentService.onContentDeleted(new ContentDeletedEvent(ContentType.ARTICLE, 7L));

        verify(commentRepository).deleteByContentTypeAndContentId(ContentType.ARTICLE, 7L);
    }
}
