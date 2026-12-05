package mediacms.content.web;

import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.http.HttpStatus;
import mediacms.config.ApiErrors;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import mediacms.common.PageResponse;
import mediacms.config.OpenApiConfig;
import mediacms.content.ContentReadService;
import mediacms.content.ContentService;
import mediacms.content.dto.ContentResponse;
import mediacms.content.dto.ContentSummary;
import mediacms.content.model.ContentType;
import mediacms.security.AuthUser;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/content")
@Tag(name = "Контент", description = "Все типы контента вместе")
public class ContentController {

    private final ContentService contentService;
    private final ContentReadService reader;

    public ContentController(ContentService contentService, ContentReadService reader) {
        this.contentService = contentService;
        this.reader = reader;
    }

    @GetMapping
    @Operation(operationId = "listContent", summary = "Лента контента", description = "Новые сверху; type - фильтр по типу; sort: createdAt, updatedAt, title, id")
    @ApiErrors({400})
    public PageResponse<ContentSummary> list(
            @Parameter(description = "ARTICLE, VIDEO или PODCAST") @RequestParam(required = false) ContentType type,
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return contentService.list(type, pageable);
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getContent", summary = "Карточка контента любого типа", description = "Засчитывает просмотр")
    @ApiErrors({404})
    public ContentResponse get(@PathVariable long id) {
        return reader.read(id, ContentResponse.class);
    }

    @DeleteMapping("/{id}")
    @Operation(operationId = "deleteContent", summary = "Удалить контент любого типа", description = "EDITOR - только свой, ADMIN - любой")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiErrors({401, 403, 404})
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public void delete(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        contentService.delete(id, null, AuthUser.from(jwt));
    }
}
