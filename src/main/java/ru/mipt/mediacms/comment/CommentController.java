package ru.mipt.mediacms.comment;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.mipt.mediacms.comment.dto.CommentRequest;
import ru.mipt.mediacms.comment.dto.ReplyRequest;
import ru.mipt.mediacms.config.OpenApiConfig;
import ru.mipt.mediacms.content.ContentType;
import ru.mipt.mediacms.security.CurrentUser;

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
@Tag(name = "Комментарии", description = "Комментарии с вложенными ответами (MongoDB)")
public class CommentController {

    private final CommentService commentService;

    @GetMapping
    @Operation(summary = "Комментарии к контенту")
    public Page<Comment> byContent(@RequestParam ContentType contentType,
                                   @RequestParam Long contentId,
                                   @ParameterObject @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC)
                                   Pageable pageable) {
        return commentService.findByContent(contentType, contentId, pageable);
    }

    @GetMapping("/search")
    @Operation(summary = "Ветки, где пользователь оставил комментарий или ответ")
    public Page<Comment> searchByAuthor(@RequestParam String author,
                                        @ParameterObject @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC)
                                        Pageable pageable) {
        return commentService.findThreadsWithAuthor(author, pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Оставить комментарий")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public Comment create(@Valid @RequestBody CommentRequest request, Authentication auth) {
        return commentService.create(request, CurrentUser.from(auth));
    }

    @PostMapping("/{id}/replies")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ответить на комментарий")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public Comment reply(@PathVariable String id, @Valid @RequestBody ReplyRequest request, Authentication auth) {
        return commentService.reply(id, request, CurrentUser.from(auth));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить комментарий (автор или ADMIN)")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public void delete(@PathVariable String id, Authentication auth) {
        commentService.delete(id, CurrentUser.from(auth));
    }
}
