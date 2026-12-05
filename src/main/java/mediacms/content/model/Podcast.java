package mediacms.content.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import mediacms.user.User;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "podcast")
public class Podcast extends Content {

    @Column(name = "audio_url", nullable = false, length = 500)
    private String audioUrl;

    @OneToMany(mappedBy = "podcast", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("number")
    private List<Episode> episodes = new ArrayList<>();

    protected Podcast() {
    }

    public Podcast(String title, User createdBy, String audioUrl, List<EpisodeDraft> episodes) {
        super(title, createdBy);
        this.audioUrl = audioUrl;
        replaceEpisodes(episodes);
    }

    public void update(String title, String audioUrl, List<EpisodeDraft> episodes) {
        setTitle(title);
        this.audioUrl = audioUrl;
        replaceEpisodes(episodes);
    }

    /**
     * Эпизоды нумеруются по порядку. Существующие обновляются на месте, лишние удаляются с конца,
     * новые добавляются: номер у сохранённого эпизода не меняется, поэтому уникальный ключ
     * (podcast_id, number) не нарушается, в каком бы порядке Hibernate ни выполнил запросы.
     */
    private void replaceEpisodes(List<EpisodeDraft> drafts) {
        for (int i = 0; i < drafts.size(); i++) {
            if (i < episodes.size()) {
                episodes.get(i).update(drafts.get(i));
            } else {
                episodes.add(new Episode(this, i + 1, drafts.get(i)));
            }
        }
        while (episodes.size() > drafts.size()) {
            episodes.remove(episodes.size() - 1);
        }
    }

    @Override
    public ContentType getType() {
        return ContentType.PODCAST;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public List<Episode> getEpisodes() {
        return Collections.unmodifiableList(episodes);
    }
}
