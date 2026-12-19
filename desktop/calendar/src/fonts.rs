//! 이 PC 에 설치된 글꼴 목록 (설정 > 글꼴 및 색상). 화면을 그리는 기기의 글꼴이어야 하므로 서버가 아니라 앱이 읽는다.

use std::collections::BTreeMap;
use windows::core::{w, Result, BOOL, PCWSTR};
use windows::Win32::Graphics::DirectWrite::{
    DWriteCreateFactory, IDWriteFactory, IDWriteFont, IDWriteLocalizedStrings, DWRITE_FACTORY_TYPE_SHARED,
    DWRITE_INFORMATIONAL_STRING_WIN32_FAMILY_NAMES,
};

/// 화면의 InstalledFont (lib/desktop.ts) 와 같은 모양
#[derive(serde::Serialize, Debug, PartialEq)]
pub struct InstalledFont {
    /// 글꼴 이름 (한글 이름이 있으면 한글). 설정에 저장되고 CSS font-family 에 그대로 쓴다
    name: String,
    /// 한글을 그릴 수 있는지
    korean: bool,
}

/// 한글 글꼴 먼저, 그 안에서는 이름순. 글자가 아니라 기호만 있는 글꼴(Wingdings 등)은 뺀다.
/// async: 글꼴이 많으면 시간이 걸려서, 창이 멈추지 않게 다른 스레드에서 읽는다
#[tauri::command(async)]
pub fn list_fonts() -> std::result::Result<Vec<InstalledFont>, String> {
    installed_fonts().map_err(|e| e.to_string())
}

fn installed_fonts() -> Result<Vec<InstalledFont>> {
    let mut families: BTreeMap<String, bool> = BTreeMap::new(); // 이름 → 한글 여부
    // SAFETY: DirectWrite 함수들. 받은 COM 객체는 windows 크레이트가 알아서 해제한다
    unsafe {
        let factory: IDWriteFactory = DWriteCreateFactory(DWRITE_FACTORY_TYPE_SHARED)?;
        let mut collection = None;
        factory.GetSystemFontCollection(&mut collection, true)?; // true: 앱을 켠 뒤 설치한 글꼴도 나온다
        let Some(collection) = collection else { return Ok(Vec::new()) };

        for i in 0..collection.GetFontFamilyCount() {
            let family = collection.GetFontFamily(i)?;
            for j in 0..family.GetFontCount() {
                // 글꼴 파일 하나가 깨져 있어도 나머지는 보여 준다
                let Ok(font) = family.GetFont(j) else { continue };
                if font.IsSymbolFont().as_bool() {
                    continue;
                }
                let korean = has_character(&font, '가');
                if !korean && !has_character(&font, 'A') {
                    continue;
                }
                if let Some(name) = family_name(&font) {
                    *families.entry(name).or_default() |= korean;
                }
            }
        }
    }
    let mut fonts: Vec<_> = families.into_iter().map(|(name, korean)| InstalledFont { name, korean }).collect();
    fonts.sort_by_key(|font| !font.korean); // 순서가 유지되는 정렬이라 이름순은 그대로
    Ok(fonts)
}

unsafe fn has_character(font: &IDWriteFont, character: char) -> bool {
    font.HasCharacter(character as u32).is_ok_and(|found| found.as_bool())
}

/// 윈도우에서 흔히 보는 글꼴 이름. DirectWrite 의 묶음 이름이 아니라 이 이름을 쓰는 이유:
/// "Arial Black" 을 "Arial" 의 한 굵기로 묶지 않고 따로 고를 수 있고, 이미 저장된 설정의 이름과도 같다
unsafe fn family_name(font: &IDWriteFont) -> Option<String> {
    let mut names: Option<IDWriteLocalizedStrings> = None;
    let mut exists = BOOL(0);
    font.GetInformationalStrings(DWRITE_INFORMATIONAL_STRING_WIN32_FAMILY_NAMES, &mut names, &mut exists).ok()?;
    let names = names.filter(|_| exists.as_bool())?;
    let index = locale_index(&names, w!("ko-kr")).or_else(|| locale_index(&names, w!("en-us"))).unwrap_or(0);

    let mut buffer = vec![0u16; names.GetStringLength(index).ok()? as usize + 1]; // +1: 끝의 0
    names.GetString(index, &mut buffer).ok()?;
    buffer.pop();
    String::from_utf16(&buffer).ok().filter(|name| !name.is_empty())
}

unsafe fn locale_index(names: &IDWriteLocalizedStrings, locale: PCWSTR) -> Option<u32> {
    let (mut index, mut exists) = (0, BOOL(0));
    names.FindLocaleName(locale, &mut index, &mut exists).ok()?;
    exists.as_bool().then_some(index)
}

#[cfg(test)]
mod tests {
    use super::*;

    /// 설치된 글꼴은 PC 마다 다르므로 윈도우에 늘 있는 것만 확인한다
    #[test]
    fn 한글_글꼴이_먼저_나오고_기호_글꼴은_없다() {
        let fonts = installed_fonts().unwrap();
        let find = |name: &str| fonts.iter().position(|f| f.name == name);

        let malgun = find("맑은 고딕").expect("한글 이름으로 나와야 한다");
        let arial = find("Arial").unwrap();
        assert!(fonts[malgun].korean && !fonts[arial].korean);
        assert!(malgun < arial);
        assert_eq!(find("Wingdings"), None);
    }
}
