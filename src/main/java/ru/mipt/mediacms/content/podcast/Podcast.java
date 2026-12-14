package ru.mipt.mediacms.content.podcast;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.mipt.mediacms.content.BaseContent;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "podcasts")
@Getter
@Setter
@NoArgsConstructor
public class Podcast extends BaseContent {

    @Column(name = "audio_url", nullable = false, length = 2048)
    private String audioUrl;

    @ElementCollection
    @CollectionTable(name = "podcast_episodes", joinColumns = @JoinColumn(name = "podcast_id"))
    @OrderBy("number ASC")
    private List<Episode> episodes = new ArrayList<>();
}
