fn main() {
    // 화면(React)에서 부를 수 있는 Rust 함수 목록. 여기 적으면 권한 이름(allow-...)이 만들어지고,
    // capabilities/calendar.json 에서 허락한 주소만 부를 수 있다
    let commands = tauri_build::AppManifest::new().commands(&["get_autostart", "set_autostart", "move_window", "open_desktop_menu", "list_fonts", "load_refresh_token", "save_refresh_token", "delete_refresh_token", "set_adjusting", "hide_window", "quit"]);
    tauri_build::try_build(tauri_build::Attributes::new().app_manifest(commands)).expect("Tauri 빌드 설정 오류");
}
