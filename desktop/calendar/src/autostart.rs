//! Windows 에 로그인하면 캘린더를 자동으로 켤지 (설정 > 고급 > 시작).
//!
//! 켜면 지금 실행 중인 프로그램의 위치가 레지스트리(HKEY_CURRENT_USER 의 Run)에 적힌다. 관리자 권한이 필요 없고,
//! 작업 관리자의 "시작 앱"에도 나온다. 사용자가 거기서 꺼도 맞게 보이도록 DB 에 따로 저장하지 않고 늘 Windows 에 묻는다.

use tauri::AppHandle;
use tauri_plugin_autostart::ManagerExt;

#[tauri::command]
pub fn get_autostart(app: AppHandle) -> Result<bool, String> {
    app.autolaunch().is_enabled().map_err(|e| e.to_string())
}

#[tauri::command]
pub fn set_autostart(app: AppHandle, enabled: bool) -> Result<(), String> {
    let autostart = app.autolaunch();
    if enabled { autostart.enable() } else { autostart.disable() }.map_err(|e| e.to_string())
}
