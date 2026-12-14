package ru.mipt.mediacms.content;

public record ContentDeletedEvent(ContentType type, Long id) {
}
