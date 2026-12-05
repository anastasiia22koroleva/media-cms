package mediacms.content.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mediacms.common.PageResponse;
import mediacms.config.OpenApiConfig;
import mediacms.content.ContentReadService;
import mediacms.content.ContentService;
import mediacms.content.dto.ContentSummary;
import mediacms.content.dto.PodcastRequest;
import mediacms.content.dto.PodcastResponse;
import mediacms.content.model.ContentType;
import mediacms.security.AuthUser;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/podcasts")
@Tag(name = "Подкасты")
public class PodcastController {

    private final ContentService contentService;
    private final ContentReadService reader;

    public PodcastController(ContentService contentService, ContentReadService reader) {
        this.contentService = contentService;
        this.reader = reader;
    }

    @GetMapping
    @Operation(operationId = "listPodcasts", summary = "Список подкастов", description = "Новые сверху")
    public PageResponse<ContentSummary> list(
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return contentService.list(ContentType.PODCAST, pageable);
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getPodcast", summary = "Подкаст по id", description = "Засчитывает просмотр")
    public PodcastResponse get(@PathVariable long id) {
        return reader.read(id, PodcastResponse.class);
    }

    @PostMapping
    @Operation(operationId = "createPodcast", summary = "Создать подкаст", description = "Роль EDITOR или ADMIN")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public ResponseEntity<PodcastResponse> create(@Valid @RequestBody PodcastRequest request,
                                               @AuthenticationPrincipal Jwt jwt) {
        PodcastResponse created = contentService.createPodcast(request, AuthUser.from(jwt));
        return ResponseEntity.created(URI.create("/api/podcasts/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(operationId = "updatePodcast", summary = "Изменить подкаст", description = "EDITOR - только свой контент, ADMIN - любой")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public PodcastResponse update(@PathVariable long id, @Valid @RequestBody PodcastRequest request,
                               @AuthenticationPrincipal Jwt jwt) {
        return contentService.updatePodcast(id, request, AuthUser.from(jwt));
    }

    @DeleteMapping("/{id}")
    @Operation(operationId = "deletePodcast", summary = "Удалить подкаст", description = "EDITOR - только свой контент, ADMIN - любой")
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public ResponseEntity<Void> delete(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        contentService.delete(id, ContentType.PODCAST, AuthUser.from(jwt));
        return ResponseEntity.noContent().build();
    }
}
