package mediacms.content.model;

public enum ContentType {
    ARTICLE(Article.class),
    VIDEO(Video.class),
    PODCAST(Podcast.class);

    private final Class<? extends Content> entityClass;

    ContentType(Class<? extends Content> entityClass) {
        this.entityClass = entityClass;
    }

    public Class<? extends Content> entityClass() {
        return entityClass;
    }
}
