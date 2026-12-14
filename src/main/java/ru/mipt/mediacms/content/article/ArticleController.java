package ru.mipt.mediacms.content.article;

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
@RequestMapping("/api/articles")
@RequiredArgsConstructor
@Tag(name = "Статьи")
public class ArticleController {

    private final ArticleService service;

    @GetMapping
    @Operation(summary = "Список статей с пагинацией")
    public Page<ArticleResponse> list(@ParameterObject @PageableDefault(sort = "id") Pageable pageable) {
        return service.findAll(pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Статья по id")
    public ArticleResponse get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать статью (AUTHOR, ADMIN)")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public ArticleResponse create(@Valid @RequestBody ArticleRequest request, Authentication auth) {
        return service.create(request, CurrentUser.from(auth));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить статью (создатель или ADMIN)")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public ArticleResponse update(@PathVariable Long id, @Valid @RequestBody ArticleRequest request, Authentication auth) {
        return service.update(id, request, CurrentUser.from(auth));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить статью (создатель или ADMIN)")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public void delete(@PathVariable Long id, Authentication auth) {
        service.delete(id, CurrentUser.from(auth));
    }
}
