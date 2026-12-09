package io.github.JamongFriend.HayaAi.assistant.presentation;

import io.github.JamongFriend.HayaAi.assistant.application.AssistantService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.Charset;
import java.util.Scanner;
import java.util.function.Supplier;

/**
 * 1~2단계용: 터미널에서 비서와 대화하기.
 * 앱이 뜨면 먼저 브리핑을 보여주고, 이후 입력을 받는다. 'exit' 입력 시 종료.
 *
 * haya.console.enabled=false 이면 등록되지 않는다 (테스트에서 실제 LLM 호출/입력 대기 방지).
 */
@Component
@ConditionalOnProperty(name = "haya.console.enabled", havingValue = "true", matchIfMissing = true)
public class ConsoleChatRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ConsoleChatRunner.class);

    private final AssistantService assistantService;

    public ConsoleChatRunner(AssistantService assistantService) {
        this.assistantService = assistantService;
    }

    @Override
    public void run(String... args) {
        System.out.println("\n=== 오늘의 브리핑 ===");
        System.out.println(safeCall(assistantService::morningBriefing));

        Scanner scanner = new Scanner(System.in, stdinCharset());
        while (true) {
            System.out.print("\n나> ");
            if (!scanner.hasNextLine()) break;
            String input = scanner.nextLine().trim();
            if (input.equalsIgnoreCase("exit")) break;
            if (input.isEmpty()) continue;

            System.out.println("아이> " + safeCall(() -> assistantService.ask(input)));
        }
    }

    // API 키 오류, 네트워크 오류 등으로 앱 전체가 죽지 않게 처리 (원인은 로그로 남김)
    private String safeCall(Supplier<String> call) {
        try {
            return call.get();
        } catch (Exception e) {
            log.warn("LLM 호출 실패", e);
            return "[오류] 지금은 답변할 수 없어요: " + e.getMessage();
        }
    }

    // Windows 콘솔(CP949)에서 한글 입력이 깨지지 않도록 콘솔 입력 인코딩으로 읽는다 (JDK 25+ stdin.encoding)
    private static Charset stdinCharset() {
        String enc = System.getProperty("stdin.encoding");
        try {
            return enc != null ? Charset.forName(enc) : Charset.defaultCharset();
        } catch (Exception e) {
            return Charset.defaultCharset();
        }
    }
}
