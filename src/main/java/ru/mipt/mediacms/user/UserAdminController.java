package ru.mipt.mediacms.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.mipt.mediacms.config.OpenApiConfig;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@Tag(name = "Администрирование", description = "Управление пользователями и ролями (только ADMIN)")
@SecurityRequirement(name = OpenApiConfig.BEARER)
public class UserAdminController {

    private final UserService userService;

    @GetMapping
    @Operation(summary = "Список пользователей")
    public Page<UserResponse> list(@ParameterObject @PageableDefault(sort = "id") Pageable pageable) {
        return userService.findAll(pageable);
    }

    @PatchMapping("/{id}/role")
    @Operation(summary = "Изменить роль пользователя (активные сессии пользователя завершаются)")
    public UserResponse changeRole(@PathVariable Long id, @Valid @RequestBody ChangeRoleRequest request) {
        return userService.changeRole(id, request.role());
    }

    @DeleteMapping("/{id}/sessions")
    @Operation(summary = "Завершить все сессии пользователя")
    public Map<String, Integer> revokeSessions(@PathVariable Long id) {
        return Map.of("revoked", userService.revokeSessions(id));
    }
}
