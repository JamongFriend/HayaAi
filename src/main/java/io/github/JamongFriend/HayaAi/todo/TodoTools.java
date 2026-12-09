package io.github.JamongFriend.HayaAi.todo;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * LLM이 직접 호출할 수 있는 "도구"들.
 * @Tool 의 description 을 보고 LLM이 언제 이 메서드를 부를지 스스로 판단한다.
 * 그래서 설명을 구체적으로 쓰는 게 중요하다.
 */
@Component
public class TodoTools {

    private final TodoRepository todoRepository;

    public TodoTools(TodoRepository todoRepository) {
        this.todoRepository = todoRepository;
    }

    @Tool(description = "오늘 날짜를 yyyy-MM-dd 형식으로 알려준다. '내일', '이번 주' 같은 표현을 날짜로 바꿀 때 사용한다.")
    public String today() {
        return LocalDate.now().toString();
    }

    @Tool(description = "아직 완료하지 않은 할 일 목록을 마감일이 빠른 순서로 조회한다.")
    public List<String> listTodos() {
        return todoRepository.findByDoneFalseOrderByDueDateAsc()
                .stream()
                .map(Todo::toString)
                .toList();
    }

    @Tool(description = "새 할 일을 추가한다.")
    @Transactional
    public String addTodo(
            @ToolParam(description = "할 일 내용") String title,
            @ToolParam(description = "마감일 (yyyy-MM-dd). 사용자가 말하지 않았으면 비워 둔다.", required = false) String dueDate) {

        LocalDate due;
        try {
            due = (dueDate == null || dueDate.isBlank()) ? null : LocalDate.parse(dueDate);
        } catch (DateTimeParseException e) {
            // LLM에게 실패 이유를 돌려주면 형식을 고쳐서 다시 호출할 수 있다
            return "날짜 형식 오류: '" + dueDate + "'. yyyy-MM-dd 형식으로 다시 시도해야 함";
        }
        Todo saved = todoRepository.save(new Todo(title, due));
        return "추가됨: " + saved;
    }

    @Tool(description = "할 일 번호(id)로 해당 할 일을 완료 처리한다. 번호를 모르면 먼저 listTodos 로 확인한다.")
    @Transactional
    public String completeTodo(@ToolParam(description = "완료할 할 일의 id") Long id) {
        return todoRepository.findById(id)
                .map(todo -> {
                    todo.complete();
                    return "완료 처리됨: " + todo;
                })
                .orElse("id " + id + " 에 해당하는 할 일이 없음");
    }
}
