package ru.mipt.mediacms.comment;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Reply {

    private String id;

    private String author;

    private String text;

    private Instant createdAt;

    private Map<String, Object> metadata = new HashMap<>();
}
