package io.github.JamongFriend.HayaAi;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// 테스트 중에는 콘솔 대화(실제 LLM 호출 + 입력 대기)를 끈다
@SpringBootTest(properties = "haya.console.enabled=false")
class HayaAiApplicationTests {

	@Test
	void contextLoads() {
	}

}
