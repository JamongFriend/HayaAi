//! 캘린더를 우클릭하면 Windows 바탕화면의 우클릭 메뉴를 연다.
//!
//! 메뉴를 흉내 내지 않고, 바탕화면(탐색기)에 "이 위치에서 우클릭했다"는 메시지를 보낸다
//! → 늘 진짜 메뉴가 나오고, 사용자가 설치한 프로그램이 넣은 항목도 그대로 있다.

use windows::core::{Interface, Result};
use windows::Win32::Foundation::{LPARAM, POINT, WPARAM};
use windows::Win32::System::Com::{CoCreateInstance, IServiceProvider, CLSCTX_LOCAL_SERVER};
use windows::Win32::System::Variant::VARIANT;
use windows::Win32::UI::Shell::{
    IShellBrowser, IShellView, IShellWindows, SID_STopLevelBrowser, ShellWindows, SVSI_DESELECTOTHERS, SWC_DESKTOP,
    SWFO_NEEDDISPATCH,
};
use windows::Win32::UI::WindowsAndMessaging::{
    GetAncestor, GetCursorPos, PostMessageW, SetForegroundWindow, GA_ROOT, WM_CONTEXTMENU,
};

#[tauri::command]
pub fn open_desktop_menu() -> std::result::Result<(), String> {
    // SAFETY: 모두 Windows API 호출. 넘기는 포인터는 이 함수 안의 변수이고, 호출이 끝난 뒤에는 쓰이지 않는다.
    // 동기 명령은 메인 스레드에서 실행되고, COM 은 Tauri 가 그 스레드에 이미 켜 두었다
    unsafe { open_menu_at_cursor() }.map_err(|e| e.to_string())
}

unsafe fn open_menu_at_cursor() -> Result<()> {
    let mut cursor = POINT::default();
    GetCursorPos(&mut cursor)?;

    let view = desktop_view()?;
    // 바탕화면에 골라 둔 아이콘이 있으면 그 파일의 메뉴(열기, 삭제 …)가 열린다 → 선택을 풀어 늘 빈 바탕화면 메뉴로
    view.SelectItem(std::ptr::null(), SVSI_DESELECTOTHERS.0 as u32)?;

    let hwnd = view.GetWindow()?;
    // 메뉴를 여는 쪽이 맨 앞이어야 다른 곳을 눌렀을 때 메뉴가 닫힌다. 방금 우클릭을 받은 우리가 넘겨줄 수 있다
    let _ = SetForegroundWindow(GetAncestor(hwnd, GA_ROOT));
    PostMessageW(Some(hwnd), WM_CONTEXTMENU, WPARAM(hwnd.0 as usize), screen_position(cursor))
}

/// 탐색기가 관리하는 창 목록에서 바탕화면을 찾는다. 창 이름(Progman 등)으로 찾으면 Windows 버전마다 구조가 달라 깨지기 쉽다
unsafe fn desktop_view() -> Result<IShellView> {
    let windows: IShellWindows = CoCreateInstance(&ShellWindows, None, CLSCTX_LOCAL_SERVER)?;
    let mut hwnd = 0;
    let empty = VARIANT::default();
    let desktop = windows.FindWindowSW(&empty, &empty, SWC_DESKTOP, &mut hwnd, SWFO_NEEDDISPATCH)?;
    let browser: IShellBrowser = desktop.cast::<IServiceProvider>()?.QueryService(&SID_STopLevelBrowser)?;
    browser.QueryActiveShellView()
}

/// 메시지 규칙: 아래 16비트가 x, 위 16비트가 y. 왼쪽·위쪽 모니터의 음수 좌표도 16비트로 잘라 담는다
fn screen_position(p: POINT) -> LPARAM {
    LPARAM((((p.y as u16 as u32) << 16) | p.x as u16 as u32) as i32 as isize)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn 음수_좌표도_담는다() {
        let packed = screen_position(POINT { x: -1500, y: 40 }).0;
        assert_eq!(packed as i16, -1500);
        assert_eq!((packed >> 16) as i16, 40);
    }
}
