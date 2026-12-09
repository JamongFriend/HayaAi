package io.github.JamongFriend.HayaAi.assistant.presentation;

import io.github.JamongFriend.HayaAi.assistant.application.AssistantTool;
import io.github.JamongFriend.HayaAi.assistant.application.TodoService;
import io.github.JamongFriend.HayaAi.assistant.domain.Todo;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * LLM이 호출하는 "입구" (사람에게 Controller 가 있다면, LLM에게는 Tools 가 있다).
 * 입력 검증과 결과 문자열 변환만 하고, 실제 로직은 TodoService 에 맡긴다.
 *
 * @Tool 의 description 을 보고 LLM이 언제 이 메서드를 부를지 스스로 판단하므로 구체적으로 쓴다.
 */
@Component
public class TodoTools implements AssistantTool {

    private final TodoService todoService;

    public TodoTools(TodoService todoService) {
        this.todoService = todoService;
    }

    @Tool(description = "오늘 날짜를 yyyy-MM-dd 형식으로 알려준다. '내일', '이번 주' 같은 표현을 날짜로 바꿀 때 사용한다.")
    public String today() {
        return LocalDate.now().toString();
    }

    @Tool(description = "아직 완료하지 않은 할 일 목록을 마감일이 빠른 순서로 조회한다.")
    public List<String> listTodos() {
        return todoService.findPending()
                .stream()
                .map(Todo::toString)
                .toList();
    }

    @Tool(description = "새 할 일을 추가한다.")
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
        return "추가됨: " + todoService.add(title, due);
    }

    @Tool(description = "할 일 번호(id)로 해당 할 일을 완료 처리한다. 번호를 모르면 먼저 listTodos 로 확인한다.")
    public String completeTodo(@ToolParam(description = "완료할 할 일의 id") Long id) {
        return todoService.complete(id)
                .map(todo -> "완료 처리됨: " + todo)
                .orElse("id " + id + " 에 해당하는 할 일이 없음");
    }
}
