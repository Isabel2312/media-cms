package ru.mipt.mediacms.user;

import jakarta.validation.constraints.NotNull;
import ru.mipt.mediacms.security.Role;

public record ChangeRoleRequest(@NotNull Role role) {
}
