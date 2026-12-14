package ru.mipt.mediacms.comment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import ru.mipt.mediacms.content.ContentType;

public interface CommentRepository extends MongoRepository<Comment, String> {

    Page<Comment> findByContentTypeAndContentId(ContentType contentType, Long contentId, Pageable pageable);

    @Query("{ '$or': [ { 'author': ?0 }, { 'replies.author': ?0 } ] }")
    Page<Comment> findThreadsWithAuthor(String author, Pageable pageable);

    long deleteByContentTypeAndContentId(ContentType contentType, Long contentId);
}
