package io.github.JamongFriend.HayaAi.infrastructure;

import io.github.JamongFriend.HayaAi.domain.Todo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TodoRepository extends JpaRepository<Todo, Long> {

    List<Todo> findByDoneFalseOrderByDueDateAsc();
}
