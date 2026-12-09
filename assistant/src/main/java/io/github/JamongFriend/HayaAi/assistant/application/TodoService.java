package io.github.JamongFriend.HayaAi.assistant.application;

import io.github.JamongFriend.HayaAi.assistant.domain.Todo;
import io.github.JamongFriend.HayaAi.assistant.infrastructure.TodoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * 할 일 비즈니스 로직.
 * LLM과 무관하게 동작하므로, 나중에 REST API 등 다른 입구가 생겨도 그대로 재사용한다.
 */
@Service
@Transactional(readOnly = true)
public class TodoService {

    private final TodoRepository todoRepository;

    public TodoService(TodoRepository todoRepository) {
        this.todoRepository = todoRepository;
    }

    /** 완료하지 않은 할 일, 마감일 빠른 순 */
    public List<Todo> findPending() {
        return todoRepository.findByDoneFalseOrderByDueDateAsc();
    }

    @Transactional
    public Todo add(String title, LocalDate dueDate) {
        return todoRepository.save(new Todo(title, dueDate));
    }

    /** 완료 처리한 할 일을 돌려준다. 해당 id가 없으면 빈 값 */
    @Transactional
    public Optional<Todo> complete(Long id) {
        Optional<Todo> todo = todoRepository.findById(id);
        todo.ifPresent(Todo::complete);   // 트랜잭션 안이라 변경 감지로 저장됨
        return todo;
    }
}
