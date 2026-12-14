package ru.mipt.mediacms.content.video;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.mipt.mediacms.content.BaseContent;

@Entity
@Table(name = "videos")
@Getter
@Setter
@NoArgsConstructor
public class Video extends BaseContent {

    @Column(nullable = false, length = 2048)
    private String url;

    @Column(name = "duration_seconds", nullable = false)
    private Integer durationSeconds;
}
