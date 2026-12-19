//! 리프레시 토큰을 Windows 자격 증명 관리자에 저장한다 → PC 를 껐다 켜도 로그인이 유지된다.
//!
//! Windows 가 사용자 계정별로 암호화해 둔다. 파일을 복사해 가거나 다른 Windows 계정으로 로그인해서는 읽을 수 없다.
//! (같은 계정으로 실행한 프로그램은 읽을 수 있다 → 그래서 쓸 때마다 바뀌고 서버에서 끊을 수 있는 리프레시 토큰만 둔다)
//! 확인: 제어판 > 자격 증명 관리자 > Windows 자격 증명 > 일반 자격 증명

use windows::core::{Error, Result, HSTRING, PWSTR};
use windows::Win32::Foundation::ERROR_NOT_FOUND;
use windows::Win32::Security::Credentials::{
    CredDeleteW, CredFree, CredReadW, CredWriteW, CREDENTIALW, CRED_PERSIST_LOCAL_MACHINE, CRED_TYPE_GENERIC,
};

/// 자격 증명 관리자에 보이는 이름
const NAME: &str = "io.github.jamongfriend.hayacalendar/refresh-token";

/// 저장된 토큰. 없으면 None
#[tauri::command]
pub fn load_refresh_token() -> std::result::Result<Option<String>, String> {
    read(NAME).map_err(|e| e.to_string())
}

/// 저장한다. 이미 있으면 덮어쓴다
#[tauri::command]
pub fn save_refresh_token(token: String) -> std::result::Result<(), String> {
    write(NAME, &token).map_err(|e| e.to_string())
}

/// 지운다. 없어도 성공
#[tauri::command]
pub fn delete_refresh_token() -> std::result::Result<(), String> {
    delete(NAME).map_err(|e| e.to_string())
}

fn read(name: &str) -> Result<Option<String>> {
    let mut found: *mut CREDENTIALW = std::ptr::null_mut();
    if let Err(e) = unsafe { CredReadW(&HSTRING::from(name), CRED_TYPE_GENERIC, None, &mut found) } {
        return if is_not_found(&e) { Ok(None) } else { Err(e) };
    }
    // SAFETY: 성공하면 found 는 Windows 가 만든 유효한 값이다. 내용을 복사한 뒤 CredFree 로 돌려준다
    let bytes = unsafe {
        let credential = &*found;
        let bytes = if credential.CredentialBlobSize == 0 {
            Vec::new()
        } else {
            std::slice::from_raw_parts(credential.CredentialBlob, credential.CredentialBlobSize as usize).to_vec()
        };
        CredFree(found.cast());
        bytes
    };
    // 우리가 쓴 값이 아니면(깨졌으면) 없는 것으로 본다 → 다시 로그인하면 덮어쓴다
    Ok(String::from_utf8(bytes).ok().filter(|token| !token.is_empty()))
}

fn write(name: &str, token: &str) -> Result<()> {
    let mut name: Vec<u16> = name.encode_utf16().chain([0]).collect();
    let mut blob = token.as_bytes().to_vec();
    let credential = CREDENTIALW {
        Type: CRED_TYPE_GENERIC,
        TargetName: PWSTR(name.as_mut_ptr()),
        CredentialBlobSize: blob.len() as u32,
        CredentialBlob: blob.as_mut_ptr(),
        Persist: CRED_PERSIST_LOCAL_MACHINE, // 재부팅해도 남고, 이 PC 밖으로 동기화되지 않는다
        ..Default::default()
    };
    // SAFETY: name 과 blob 은 이 호출이 끝날 때까지 살아 있다. Windows 는 내용을 복사해 간다
    unsafe { CredWriteW(&credential, 0) }
}

fn delete(name: &str) -> Result<()> {
    match unsafe { CredDeleteW(&HSTRING::from(name), CRED_TYPE_GENERIC, None) } {
        Err(e) if !is_not_found(&e) => Err(e),
        _ => Ok(()),
    }
}

fn is_not_found(e: &Error) -> bool {
    e.code() == ERROR_NOT_FOUND.to_hresult()
}

#[cfg(test)]
mod tests {
    use super::*;

    /// 진짜 자격 증명 관리자에 다른 이름으로 저장했다 지운다 (앱의 로그인은 건드리지 않는다)
    #[test]
    fn 저장하고_덮어쓰고_지운다() {
        let name = format!("{NAME}-test-{}", std::process::id());
        assert_eq!(read(&name).unwrap(), None);

        write(&name, "first").unwrap();
        write(&name, "second-토큰").unwrap();
        let saved = read(&name);
        delete(&name).unwrap(); // 확인이 실패해도 남지 않게 먼저 지운다

        assert_eq!(saved.unwrap().as_deref(), Some("second-토큰"));
        assert_eq!(read(&name).unwrap(), None);
        delete(&name).unwrap(); // 없는 것을 지워도 성공
    }
}
