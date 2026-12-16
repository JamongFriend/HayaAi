package io.github.JamongFriend.HayaAi.auth;

/**
 * 테스트에서 함께 쓰는 계정·키 값. 실제 .env 와 무관한 테스트 전용 값이다.
 */
public final class TestAuthValues {

	public static final String USERNAME = "tester";
	public static final String PASSWORD = "test";
	/** "test" 의 BCrypt 해시 (cost 10) */
	public static final String PASSWORD_HASH = "$2a$10$xo2.TOeXBYSb.AQRfT7Xq.kIMSRkcFyL0ELwcJKcUzZEjVSP0wqsS";
	/** "01234567890123456789012345678901" (32바이트) 의 Base64 */
	public static final String JWT_SECRET = "MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=";
	public static final String ISSUER = "hayaai";

	private TestAuthValues() {
	}
}
