package mediacms.content.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import mediacms.user.User;

import java.time.Instant;

@Entity
@Table(name = "article")
public class Article extends Content {

    @Column(nullable = false, columnDefinition = "text")
    private String text;

    @Column(nullable = false, length = 100)
    private String author;

    @Column(name = "published_at", nullable = false)
    private Instant publishedAt;

    protected Article() {
    }

    public Article(String title, User createdBy, String text, String author, Instant publishedAt) {
        super(title, createdBy);
        this.text = text;
        this.author = author;
        this.publishedAt = publishedAt;
    }

    public void update(String title, String text, String author, Instant publishedAt) {
        setTitle(title);
        this.text = text;
        this.author = author;
        this.publishedAt = publishedAt;
    }

    @Override
    public ContentType getType() {
        return ContentType.ARTICLE;
    }

    public String getText() {
        return text;
    }

    public String getAuthor() {
        return author;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }
}
