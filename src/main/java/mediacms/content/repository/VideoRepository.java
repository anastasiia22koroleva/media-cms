package mediacms.content.repository;

import mediacms.content.model.Video;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VideoRepository extends JpaRepository<Video, Long> {

    @Override
    @EntityGraph(attributePaths = "createdBy")
    Page<Video> findAll(Pageable pageable);
}
