package mediacms.analytics;

import mediacms.config.ApiErrors;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import mediacms.config.OpenApiConfig;
import mediacms.content.model.ContentType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@Tag(name = "Рекомендации и аналитика", description = "Данные из Redis")
public class AnalyticsController {

    private final PopularContentService popular;
    private final ViewAnalytics analytics;

    public AnalyticsController(PopularContentService popular, ViewAnalytics analytics) {
        this.popular = popular;
        this.analytics = analytics;
    }

    @GetMapping("/api/content/popular")
    @Operation(operationId = "popularContent", summary = "Топ популярного",
            description = "Самый просматриваемый контент за последний час или за всё время (Redis Sorted Set)")
    @ApiErrors({400})
    public List<PopularContent> popular(
            @Parameter(description = "LAST_HOUR или ALL_TIME")
            @RequestParam(defaultValue = "LAST_HOUR") PopularityPeriod period,
            @Parameter(description = "ARTICLE, VIDEO или PODCAST; без параметра - все типы")
            @RequestParam(required = false) ContentType type,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "не меньше 1") @Max(value = 50, message = "не больше 50") int limit) {
        return popular.popular(type, period, limit);
    }

    @GetMapping("/api/content/{id}/stats")
    @Operation(operationId = "contentStats", summary = "Просмотры карточки", description = "Всего (счётчик INCR) и за последний час")
    @ApiErrors({404})
    public ContentStats stats(@PathVariable long id) {
        return popular.stats(id);
    }

    @GetMapping("/api/analytics/views/daily")
    @Operation(operationId = "dailyViews", summary = "Просмотры по дням", description = "Весь контент, от сегодня назад. Роль EDITOR или ADMIN")
    @ApiErrors({400, 401, 403})
    @SecurityRequirement(name = OpenApiConfig.BEARER)
    public List<DailyViews> daily(@RequestParam(defaultValue = "7") @Min(value = 1, message = "не меньше 1") @Max(value = 90, message = "не больше 90") int days) {
        return analytics.dailyViews(days);
    }
}
