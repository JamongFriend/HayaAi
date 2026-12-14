package io.github.JamongFriend.HayaAi.calendar.desktop;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** 창이 살아 있는 동안은 기다리고, 파이프가 닫히면 종료한다 */
class ParentProcessWatcherTest {

    @Test
    void 파이프가_닫힐_때만_종료한다() throws Exception {
        CountDownLatch shutdown = new CountDownLatch(1);
        try (PipedOutputStream window = new PipedOutputStream()) {
            new ParentProcessWatcher(new PipedInputStream(window), shutdown::countDown).start();
            assertFalse(shutdown.await(300, TimeUnit.MILLISECONDS));
        }
        assertTrue(shutdown.await(5, TimeUnit.SECONDS));
    }

    @Test
    void 파이프가_깨져도_종료한다() {
        CountDownLatch shutdown = new CountDownLatch(1);
        InputStream broken = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("파이프가 깨짐");
            }
        };
        new ParentProcessWatcher(broken, shutdown::countDown).waitForParentExit();
        assertEquals(0, shutdown.getCount());
    }
}
