package mediacms.content.repository;

import mediacms.content.model.Podcast;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PodcastRepository extends JpaRepository<Podcast, Long> {

    @Override
    @EntityGraph(attributePaths = "createdBy")
    Page<Podcast> findAll(Pageable pageable);
}
