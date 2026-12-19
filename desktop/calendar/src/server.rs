//! 캘린더 서버(Spring Boot jar)를 켜고, 준비를 기다리고, 끈다.

use std::fs::File;
use std::io::{Read, Write};
use std::net::{SocketAddr, TcpListener, TcpStream};
use std::os::windows::process::CommandExt;
use std::path::{Path, PathBuf};
use std::process::{Child, Command, Stdio};
use std::time::{Duration, Instant};

/// 데스크톱 창 전용 포트. 개발용 bootRun(8080)과 동시에 켜도 부딪히지 않는다.
/// 고정 값인 이유: 화면이 이 주소로 API 를 부른다 (frontend/calendar 의 lib/server.ts 와 같은 값).
const PORT: u16 = 18080;

/// 서버가 DB 연결을 기다리는 시간. PC 를 켠 직후에는 MySQL 이 캘린더보다 늦게 켜질 수 있다.
/// 서버를 껐다 켜며 다시 해 보지 않고, 커넥션 풀(Hikari)이 이 시간 동안 연결을 계속 시도하게 한다
const DB_WAIT: Duration = Duration::from_secs(120);

/// 서버가 정상 종료할 시간. 넘으면 강제로 끈다
const STOP_TIMEOUT: Duration = Duration::from_secs(5);

/// 검은 콘솔 창을 띄우지 않는 Windows 옵션 (CREATE_NO_WINDOW)
const NO_CONSOLE: u32 = 0x0800_0000;

pub struct Server {
    process: Child,
}

impl Server {
    pub fn start(log_file: &Path) -> Result<Server, String> {
        let root = repository_root();
        let jar = root.join("app-calendar/build/libs/app-calendar-0.0.1-SNAPSHOT.jar");
        if !jar.exists() {
            return Err(format!("서버 파일이 없어요.\n{}", jar.display()));
        }
        // 다른 프로그램이 이 포트를 쓰고 있으면, 그 프로그램의 화면을 캘린더로 잘못 열 수 있다 → 먼저 확인한다
        if TcpListener::bind(address()).is_err() {
            return Err(format!("{PORT} 포트를 다른 프로그램이 쓰고 있어요."));
        }
        let log = File::create(log_file).map_err(|e| format!("로그 파일을 만들지 못했어요.\n{e}"))?;
        let log_errors = log.try_clone().map_err(|e| e.to_string())?;

        let process = Command::new("java")
            .arg("-Dstdout.encoding=UTF-8")
            .arg("-jar")
            .arg(&jar)
            .arg(format!("--server.port={PORT}"))
            .arg("--calendar.desktop.exit-with-parent=true")
            .arg(format!("--spring.datasource.hikari.initialization-fail-timeout={}", DB_WAIT.as_millis()))
            .current_dir(&root) // 서버가 여기서 .env (DB 비밀번호)를 읽는다
            .stdin(Stdio::piped()) // 이 파이프가 닫히면 서버가 스스로 끝난다 (ParentProcessWatcher)
            .stdout(log)
            .stderr(log_errors)
            .creation_flags(NO_CONSOLE)
            .spawn()
            .map_err(|e| format!("Java 를 실행하지 못했어요.\n{e}"))?;
        Ok(Server { process })
    }

    /// 켜지는 도중에 서버가 꺼졌는지 (DB 연결 실패 등)
    pub fn has_exited(&mut self) -> bool {
        !matches!(self.process.try_wait(), Ok(None))
    }

    /// 파이프를 닫아 정상 종료를 부탁하고, 시간 안에 끝나지 않으면 강제로 끈다
    pub fn stop(mut self) {
        drop(self.process.stdin.take());
        let deadline = Instant::now() + STOP_TIMEOUT;
        while Instant::now() < deadline {
            if self.has_exited() {
                return;
            }
            std::thread::sleep(Duration::from_millis(50));
        }
        let _ = self.process.kill();
        let _ = self.process.wait();
    }
}

/// 캘린더 화면이 200 으로 응답하는지. HTTP 라이브러리를 더하지 않으려고 요청 한 줄을 직접 보낸다
pub fn is_ready() -> bool {
    let check = || -> std::io::Result<bool> {
        let mut stream = TcpStream::connect_timeout(&address(), Duration::from_millis(500))?;
        stream.set_read_timeout(Some(Duration::from_secs(2)))?;
        write!(stream, "GET / HTTP/1.1\r\nHost: 127.0.0.1:{PORT}\r\nConnection: close\r\n\r\n")?;
        let mut status = [0u8; 12]; // "HTTP/1.1 200"
        stream.read_exact(&mut status)?;
        Ok(status.ends_with(b"200"))
    };
    check().unwrap_or(false)
}

fn address() -> SocketAddr {
    SocketAddr::from(([127, 0, 0, 1], PORT))
}

/// 지금은 저장소에서 빌드한 jar 를 쓴다. 설치 파일을 만들 때(4단계) 설치 폴더로 바꾼다
fn repository_root() -> PathBuf {
    Path::new(env!("CARGO_MANIFEST_DIR"))
        .ancestors()
        .nth(2)
        .expect("desktop/calendar 는 저장소 안에 있다")
        .to_path_buf()
}
