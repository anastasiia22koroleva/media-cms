package mediacms.content.web;

import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.http.HttpStatus;
import mediacms.config.ApiErrors;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mediacms.common.PageResponse;
import mediacms.config.OpenApiConfig;
import mediacms.content.ContentReadService;
import mediacms.content.ContentService;
import mediacms.content.dto.ContentSummary;
import mediacms.content.dto.VideoRequest;
import mediacms.content.dto.VideoResponse;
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
@RequestMapping("/api/videos")
@Tag(name = "Видео")
public class VideoController {

    private final ContentService contentService;
    private final ContentReadService reader;

    public VideoController(ContentService contentService, ContentReadService reader) {
        this.contentService = contentService;
        this.reader = reader;
    }

    @GetMapping
    @Operation(operationId = "listVideos", summary = "Список видео", description = "Новые сверху; sort: createdAt, updatedAt, title, id")
    @ApiErrors({400})
    public PageResponse<ContentSummary> list(
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return contentService.list(ContentType.VIDEO, pageable);
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getVideo", summary = "Видео по id", description = "Засчитывает просмотр")
    @ApiErrors({404})
    public VideoResponse get(@PathVariable long id) {
        return reader.read(id, VideoResponse.class);
    }

    @PostMapping
    @Operation(operationId = "createVideo", summary = "Добавить видео", description = "Роль EDITOR или ADMIN")
    @ResponseStatus(HttpStatus.CREATED)
    @ApiErrors({400, 401, 403})
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public ResponseEntity<VideoResponse> create(@Valid @RequestBody VideoRequest request,
                                               @AuthenticationPrincipal Jwt jwt) {
        VideoResponse created = contentService.createVideo(request, AuthUser.from(jwt));
        return ResponseEntity.created(URI.create("/api/videos/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(operationId = "updateVideo", summary = "Изменить видео", description = "EDITOR - только свой контент, ADMIN - любой")
    @ApiErrors({400, 401, 403, 404})
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public VideoResponse update(@PathVariable long id, @Valid @RequestBody VideoRequest request,
                               @AuthenticationPrincipal Jwt jwt) {
        return contentService.updateVideo(id, request, AuthUser.from(jwt));
    }

    @DeleteMapping("/{id}")
    @Operation(operationId = "deleteVideo", summary = "Удалить видео", description = "EDITOR - только свой контент, ADMIN - любой")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiErrors({401, 403, 404})
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public void delete(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
        contentService.delete(id, ContentType.VIDEO, AuthUser.from(jwt));
    }
}
