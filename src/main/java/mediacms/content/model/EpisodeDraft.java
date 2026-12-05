package mediacms.content.model;

/** Данные эпизода до сохранения: номер эпизоду назначает подкаст по порядку в списке. */
public record EpisodeDraft(String title, int durationSeconds) {
}
