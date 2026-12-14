//! 바탕화면에 붙어 있는 창: 보이기/숨기기, 위치·크기 바꾸기, 트레이 아이콘.

use std::time::Duration;
use tauri::menu::{Menu, MenuItem};
use tauri::tray::{MouseButton, MouseButtonState, TrayIconBuilder, TrayIconEvent};
use tauri::{App, AppHandle, Manager, WebviewWindow};
use tauri_plugin_window_state::{AppHandleExt, StateFlags};
use windows::Win32::UI::Input::KeyboardAndMouse::{GetAsyncKeyState, VK_LBUTTON};
use windows::Win32::UI::WindowsAndMessaging::GetForegroundWindow;

/// 기억할 것은 위치와 크기뿐. 숨긴 채로 끝내도 다음에는 보이게 켜진다
pub const REMEMBERED: StateFlags = StateFlags::POSITION.union(StateFlags::SIZE);

/// 창 옮기기 (머리글의 이동 버튼). 마우스를 누른 채로 부르면 뗄 때까지 창이 따라온다.
#[tauri::command]
pub fn move_window(app: AppHandle, window: WebviewWindow) -> Result<(), String> {
    window.start_dragging().map_err(|e| e.to_string())?;
    // start_dragging 은 시작만 시키고 바로 돌아온다. 마우스를 뗄 때까지 기다렸다가 위치를 저장한다
    std::thread::spawn(move || {
        while left_button_down() {
            std::thread::sleep(Duration::from_millis(100));
        }
        // 저장은 창을 다루는 메인 스레드에서. 끌기가 완전히 끝난 다음 차례에 실행된다
        let handle = app.clone();
        let _ = app.run_on_main_thread(move || {
            let _ = handle.save_window_state(REMEMBERED);
        });
    });
    Ok(())
}

fn left_button_down() -> bool {
    // SAFETY: 키 번호를 주고 상태 값만 돌려받는다. 최상위 비트가 1(음수)이면 눌려 있는 것
    unsafe { GetAsyncKeyState(VK_LBUTTON.0.into()) < 0 }
}

/// 위치·크기 바꾸기를 시작하고 끝낸다 (옵션 메뉴 > 창 위치·크기).
/// 평소에는 크기가 고정되고 다른 창 뒤에 있다. 바꾸는 동안만 앞으로 나온다.
#[tauri::command]
pub fn set_adjusting(app: AppHandle, window: WebviewWindow, adjusting: bool) -> Result<(), String> {
    let change = || -> tauri::Result<()> {
        window.set_resizable(adjusting)?;
        if adjusting {
            raise(&window)
        } else {
            window.set_always_on_bottom(true)
        }
    };
    change().map_err(|e| e.to_string())?;
    if !adjusting {
        // 끝낼 때 바로 저장한다 → 프로그램이 강제 종료돼도 바꾼 위치가 남는다
        app.save_window_state(REMEMBERED).map_err(|e| e.to_string())?;
    }
    Ok(())
}

#[tauri::command]
pub fn hide_window(window: WebviewWindow) -> Result<(), String> {
    window.hide().map_err(|e| e.to_string())
}

#[tauri::command]
pub fn quit(app: AppHandle) {
    app.exit(0); // RunEvent::Exit 에서 서버도 끈다 (main.rs)
}

/// 다른 창 앞으로 잠깐 꺼낸다. 다른 창을 누르면 다시 뒤로 간다 (return_to_bottom)
pub fn bring_to_front(app: &AppHandle) {
    if let Some(window) = app.get_webview_window("main") {
        let _ = window.show();
        let _ = raise(&window);
        let _ = window.set_focus();
    }
}

/// 맨 앞으로 올린다. "늘 위"를 켰다 끄면, 늘 위에 있는 창은 아니면서 보통 창들 중 맨 앞이 된다
fn raise(window: &WebviewWindow) -> tauri::Result<()> {
    window.set_always_on_bottom(false)?;
    window.set_always_on_top(true)?;
    window.set_always_on_top(false)
}

/// 창이 포커스를 잃었을 때 다시 맨 뒤로 보낸다.
///
/// 포커스가 창에서 그 안의 웹 화면으로 넘어갈 때도 불린다. Tauri 의 is_focused 는 이때도 false 라서,
/// Windows 에 "지금 맨 앞에서 쓰고 있는 창"을 물어 정말 다른 창으로 갔는지 확인한다.
pub fn return_to_bottom(window: &tauri::Window) {
    // SAFETY: 인자 없이 창 핸들 값 하나만 돌려받는다
    let in_use = unsafe { GetForegroundWindow() };
    if window.hwnd().is_ok_and(|ours| ours != in_use) {
        let _ = window.set_always_on_bottom(true);
    }
}

/// 작업 표시줄에는 없으므로, 숨긴 창을 다시 여는 길은 트레이 아이콘이다
pub fn create_tray(app: &App) -> tauri::Result<()> {
    let show = MenuItem::with_id(app, "show", "캘린더 보이기", true, None::<&str>)?;
    let quit = MenuItem::with_id(app, "quit", "종료", true, None::<&str>)?;
    TrayIconBuilder::new()
        .icon(app.default_window_icon().expect("icons/icon.ico").clone())
        .tooltip("캘린더")
        .menu(&Menu::with_items(app, &[&show, &quit])?)
        .show_menu_on_left_click(false)
        .on_menu_event(|app, event| match event.id.as_ref() {
            "show" => bring_to_front(app),
            "quit" => app.exit(0),
            _ => {}
        })
        .on_tray_icon_event(|tray, event| {
            if let TrayIconEvent::Click { button: MouseButton::Left, button_state: MouseButtonState::Up, .. } = event {
                bring_to_front(tray.app_handle());
            }
        })
        .build(app)?;
    Ok(())
}
