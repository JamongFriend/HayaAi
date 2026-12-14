package io.github.JamongFriend.HayaAi.calendar.desktop;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

/**
 * 데스크톱 창(desktop/calendar)이 이 서버를 켰을 때, 창이 사라지면 서버도 스스로 끝낸다.
 *
 * 원리: 창 프로그램은 서버를 켤 때 서버의 표준 입력에 파이프를 연결하고 아무것도 쓰지 않는다.
 * 창 프로그램이 끝나면 (정상 종료든, 강제 종료든) 운영체제가 파이프를 닫고, 여기서 읽기가 끝난다(EOF).
 *
 * 왜 이 방식인가
 * - 종료 API(/shutdown)를 두면 이 PC 의 다른 프로그램도 서버를 끌 수 있고, 창이 강제 종료되면 부르지도 못한다
 * - 프로세스를 강제로 끄는 것과 달리 스프링이 정상 종료된다 (처리 중인 요청, DB 연결 정리)
 *
 * 창이 켠 경우에만 동작한다 (calendar.desktop.exit-with-parent=true). bootRun 이나 java -jar 로 켜면 이 빈은 없다.
 */
@Component
@ConditionalOnProperty("calendar.desktop.exit-with-parent")
public class ParentProcessWatcher {

    private final InputStream parentPipe;
    private final Runnable shutdown;

    @Autowired
    public ParentProcessWatcher(ConfigurableApplicationContext context) {
        this(System.in, () -> System.exit(SpringApplication.exit(context)));
    }

    ParentProcessWatcher(InputStream parentPipe, Runnable shutdown) {
        this.parentPipe = parentPipe;
        this.shutdown = shutdown;
    }

    /** 읽기는 창이 끝날 때까지 멈춰 있으므로 별도 스레드에서. 데몬이라 서버가 다른 이유로 끝날 때 붙잡지 않는다 */
    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        Thread.ofPlatform().daemon().name("parent-watcher").start(this::waitForParentExit);
    }

    void waitForParentExit() {
        try {
            while (parentPipe.read() != -1) {
                // 창은 아무것도 보내지 않는다. 혹시 들어온 값은 버린다
            }
        } catch (IOException e) {
            // 파이프가 깨진 것도 창이 사라진 것이다
        }
        shutdown.run();
    }
}
