package ru.mipt.mediacms.comment;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import ru.mipt.mediacms.content.ContentType;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Document(collection = "comments")
@CompoundIndexes({
        @CompoundIndex(name = "content_created_idx", def = "{'contentType': 1, 'contentId': 1, 'createdAt': -1}"),
        @CompoundIndex(name = "reply_author_idx", def = "{'replies.author': 1}")
})
@Getter
@Setter
@NoArgsConstructor
public class Comment {

    @Id
    private String id;

    private ContentType contentType;

    private Long contentId;

    @Indexed
    private String author;

    private String text;

    private Instant createdAt;

    private Map<String, Object> metadata = new HashMap<>();

    private List<Reply> replies = new ArrayList<>();

    public Comment(ContentType contentType, Long contentId, String author, String text,
                   Instant createdAt, Map<String, Object> metadata) {
        this.contentType = contentType;
        this.contentId = contentId;
        this.author = author;
        this.text = text;
        this.createdAt = createdAt;
        this.metadata = metadata == null ? new HashMap<>() : new HashMap<>(metadata);
    }
}
