package ru.mipt.mediacms.content.podcast;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.mipt.mediacms.config.OpenApiConfig;
import ru.mipt.mediacms.security.CurrentUser;

@RestController
@RequestMapping("/api/podcasts")
@RequiredArgsConstructor
@Tag(name = "Подкасты")
public class PodcastController {

    private final PodcastService service;

    @GetMapping
    @Operation(summary = "Список подкастов с пагинацией")
    public Page<PodcastResponse> list(@ParameterObject @PageableDefault(sort = "id") Pageable pageable) {
        return service.findAll(pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Подкаст по id")
    public PodcastResponse get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать подкаст (AUTHOR, ADMIN)")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public PodcastResponse create(@Valid @RequestBody PodcastRequest request, Authentication auth) {
        return service.create(request, CurrentUser.from(auth));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить подкаст (создатель или ADMIN)")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public PodcastResponse update(@PathVariable Long id, @Valid @RequestBody PodcastRequest request, Authentication auth) {
        return service.update(id, request, CurrentUser.from(auth));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить подкаст (создатель или ADMIN)")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public void delete(@PathVariable Long id, Authentication auth) {
        service.delete(id, CurrentUser.from(auth));
    }
}
