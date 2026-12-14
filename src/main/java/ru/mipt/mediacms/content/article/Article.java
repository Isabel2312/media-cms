package ru.mipt.mediacms.content.article;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.mipt.mediacms.content.BaseContent;

import java.time.LocalDate;

@Entity
@Table(name = "articles")
@Getter
@Setter
@NoArgsConstructor
public class Article extends BaseContent {

    @Column(name = "body", nullable = false, length = 100_000)
    private String text;

    @Column(nullable = false, length = 100)
    private String author;

    @Column(name = "published_at", nullable = false)
    private LocalDate publishedAt;
}
