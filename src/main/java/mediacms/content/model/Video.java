package mediacms.content.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import mediacms.user.User;

@Entity
@Table(name = "video")
public class Video extends Content {

    @Column(nullable = false, length = 500)
    private String url;

    @Column(name = "duration_seconds", nullable = false)
    private int durationSeconds;

    protected Video() {
    }

    public Video(String title, User createdBy, String url, int durationSeconds) {
        super(title, createdBy);
        this.url = url;
        this.durationSeconds = durationSeconds;
    }

    public void update(String title, String url, int durationSeconds) {
        setTitle(title);
        this.url = url;
        this.durationSeconds = durationSeconds;
    }

    @Override
    public ContentType getType() {
        return ContentType.VIDEO;
    }

    public String getUrl() {
        return url;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }
}
