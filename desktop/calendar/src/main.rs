//! HayaAi 캘린더의 데스크톱 창.
//!
//! 화면(React)은 이 프로그램 안에 들어 있고(frontend/calendar/dist), 일정은 서버 API 로 주고받는다.
//! 서버(Spring Boot)를 켠다 → 준비되면 시작 화면(starting.html)을 캘린더로 바꾼다 → 종료하면 서버도 끈다 (server.rs).
//! 창은 테두리 없이 투명하고 늘 다른 창 뒤에 있다 (tauri.conf.json, window.rs).
//! 일정 기능은 모두 서버와 React 화면에 있다.

// 배포용으로 빌드하면 콘솔 창 없이 실행
#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]

mod autostart;
mod desktop_menu;
mod fonts;
mod server;
mod token_store;
mod window;

use server::Server;
use std::sync::Mutex;
use std::time::{Duration, Instant};
use tauri::{AppHandle, Manager, RunEvent, WebviewWindow, WindowEvent};

/// 서버가 켜지기를 기다리는 최대 시간. 서버가 DB 를 기다리는 시간(server::DB_WAIT)보다 길어야 한다
const START_TIMEOUT: Duration = Duration::from_secs(180);

/// 켜 둔 서버. 여는 스레드와 종료 처리가 함께 쓰므로 Mutex 로 감싼다
struct RunningServer(Mutex<Option<Server>>);

fn main() {
    tauri::Builder::default()
        // 이미 켜져 있는데 또 실행하면 새로 켜지 않고 있던 창을 앞으로 가져온다
        .plugin(tauri_plugin_single_instance::init(|app, _args, _cwd| {
            window::bring_to_front(app);
        }))
        .plugin(tauri_plugin_autostart::Builder::new().build())
        // 창을 만들 때 지난 위치와 크기를 되살린다
        .plugin(tauri_plugin_window_state::Builder::new().with_state_flags(window::REMEMBERED).build())
        .invoke_handler(tauri::generate_handler![
            autostart::get_autostart,
            autostart::set_autostart,
            desktop_menu::open_desktop_menu,
            fonts::list_fonts,
            token_store::load_refresh_token,
            token_store::save_refresh_token,
            token_store::delete_refresh_token,
            window::move_window,
            window::set_adjusting,
            window::hide_window,
            window::quit
        ])
        .on_window_event(|window, event| match event {
            WindowEvent::Focused(false) => window::return_to_bottom(window),
            // Alt+F4 를 실수로 눌러도 꺼지지 않게 숨기기만 한다. 끝내기는 옵션 메뉴나 트레이의 "종료"
            WindowEvent::CloseRequested { api, .. } => {
                api.prevent_close();
                let _ = window.hide();
            }
            _ => {}
        })
        .manage(RunningServer(Mutex::new(None)))
        .setup(|app| {
            window::create_tray(app)?;
            let window = app.get_webview_window("main").expect("tauri.conf.json 의 main 창");
            let handle = app.handle().clone();
            // 서버가 켜지는 몇 초 동안 창이 멈추지 않게 다른 스레드에서 기다린다
            std::thread::spawn(move || {
                if let Err(message) = open_calendar(&handle, &window) {
                    // {:?} 는 문자열을 따옴표와 \n 으로 감싸 준다 → JS 문자열로 그대로 쓸 수 있다
                    let _ = window.eval(format!("showError({message:?})"));
                }
            });
            Ok(())
        })
        .build(tauri::generate_context!())
        .expect("창을 만들지 못했습니다")
        .run(|app, event| {
            if let RunEvent::Exit = event {
                let server = app.state::<RunningServer>().0.lock().unwrap().take();
                if let Some(server) = server {
                    server.stop();
                }
            }
        });
}

fn open_calendar(app: &AppHandle, window: &WebviewWindow) -> Result<(), String> {
    let log_dir = app.path().app_log_dir().map_err(|e| e.to_string())?;
    std::fs::create_dir_all(&log_dir).map_err(|e| e.to_string())?;
    let log_file = log_dir.join("server.log");

    let state = app.state::<RunningServer>();
    *state.0.lock().unwrap() = Some(Server::start(&log_file)?);

    let deadline = Instant::now() + START_TIMEOUT;
    while !server::is_ready() {
        let exited = match state.0.lock().unwrap().as_mut() {
            Some(server) => server.has_exited(),
            None => return Ok(()), // 기다리는 동안 창을 닫았다
        };
        if exited || Instant::now() > deadline {
            return Err(format!(
                "캘린더 서버를 켜지 못했어요. MySQL 이 켜져 있는지 확인해 주세요.\n자세한 내용: {}",
                log_file.display()
            ));
        }
        std::thread::sleep(Duration::from_millis(200));
    }
    window.eval("location.replace('/')").map_err(|e| e.to_string())
}
