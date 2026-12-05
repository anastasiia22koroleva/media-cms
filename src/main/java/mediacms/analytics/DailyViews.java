package mediacms.analytics;

import java.time.LocalDate;

public record DailyViews(LocalDate date, long views) {
}
