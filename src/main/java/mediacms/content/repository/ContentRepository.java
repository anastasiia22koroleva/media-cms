package mediacms.content.repository;

import mediacms.content.model.Content;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ContentRepository extends JpaRepository<Content, Long> {

    @Override
    @EntityGraph(attributePaths = "createdBy")
    Page<Content> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "createdBy")
    List<Content> findAllByIdIn(Collection<Long> ids);
}
