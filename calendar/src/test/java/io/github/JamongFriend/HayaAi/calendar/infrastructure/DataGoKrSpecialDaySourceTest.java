package io.github.JamongFriend.HayaAi.calendar.infrastructure;

import io.github.JamongFriend.HayaAi.calendar.application.SpecialDaySource.Entry;
import io.github.JamongFriend.HayaAi.calendar.application.SpecialDaySource.SpecialDaySourceException;
import io.github.JamongFriend.HayaAi.calendar.domain.specialday.SpecialDayKind;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 특일 정보 API 응답 읽기 (네트워크 없이 응답 문자열만) */
class DataGoKrSpecialDaySourceTest {

    private final DataGoKrSpecialDaySource source = new DataGoKrSpecialDaySource("key", "https://example.test/svc");

    @Test
    void 여러_개면_item이_배열() {
        String body = """
                {"response":{"header":{"resultCode":"00","resultMsg":"NORMAL SERVICE."},
                 "body":{"items":{"item":[
                   {"dateKind":"01","dateName":"1월1일","isHoliday":"Y","locdate":20260101,"seq":1},
                   {"dateKind":"01","dateName":"기독탄신일","isHoliday":"Y","locdate":20261225,"seq":1}
                 ]},"numOfRows":100,"pageNo":1,"totalCount":2}}}
                """;

        assertEquals(List.of(new Entry(LocalDate.of(2026, 1, 1), "1월1일", SpecialDayKind.HOLIDAY), new Entry(LocalDate.of(2026, 12, 25), "기독탄신일", SpecialDayKind.HOLIDAY)),
                source.parse(body, SpecialDayKind.HOLIDAY));
    }

    @Test
    void 하나면_item이_객체() {
        String body = """
                {"response":{"header":{"resultCode":"00"},
                 "body":{"items":{"item":{"dateName":"기독탄신일","isHoliday":"Y","locdate":20261225}},"totalCount":1}}}
                """;

        assertEquals(List.of(new Entry(LocalDate.of(2026, 12, 25), "기독탄신일", SpecialDayKind.HOLIDAY)), source.parse(body, SpecialDayKind.HOLIDAY));
    }

    @Test
    void 없으면_items가_빈_문자열() {
        String body = """
                {"response":{"header":{"resultCode":"00"},"body":{"items":"","totalCount":0}}}
                """;

        assertEquals(List.of(), source.parse(body, SpecialDayKind.HOLIDAY));
    }

    @Test
    void 키_오류는_XML로_와서_실패로_처리() {
        String body = "<OpenAPI_ServiceResponse><cmmMsgHeader><returnReasonCode>30</returnReasonCode></cmmMsgHeader></OpenAPI_ServiceResponse>";

        assertThrows(SpecialDaySourceException.class, () -> source.parse(body, SpecialDayKind.HOLIDAY));
    }

    @Test
    void 결과_코드가_00이_아니면_실패() {
        String body = """
                {"response":{"header":{"resultCode":"22","resultMsg":"LIMITED NUMBER OF SERVICE REQUESTS EXCEEDS ERROR."}}}
                """;

        SpecialDaySourceException e = assertThrows(SpecialDaySourceException.class, () -> source.parse(body, SpecialDayKind.HOLIDAY));
        assertTrue(e.getMessage().contains("22"));
    }

    @Test
    void 디코딩_키는_인코딩하고_인코딩_키는_그대로() {
        assertTrue(new DataGoKrSpecialDaySource("ab+c/d==", "https://x.test").uriFor("getRestDeInfo", 2026).toString()
                .contains("serviceKey=ab%2Bc%2Fd%3D%3D&solYear=2026"));
        assertTrue(new DataGoKrSpecialDaySource("ab%2Bc", "https://x.test").uriFor("getRestDeInfo", 2026).toString()
                .contains("serviceKey=ab%2Bc&"));
    }

    @Test
    void 절기는_isHoliday가_N이어도_받는다() {
        String body = """
                {"response":{"header":{"resultCode":"00"},
                 "body":{"items":{"item":{"dateKind":"02","dateName":"대설","isHoliday":"N","locdate":20261207}},"totalCount":1}}}
                """;

        assertEquals(List.of(new Entry(LocalDate.of(2026, 12, 7), "대설", SpecialDayKind.SOLAR_TERM)),
                source.parse(body, SpecialDayKind.SOLAR_TERM));
    }

    @Test
    void 기능_이름이_주소에_들어간다() {
        assertTrue(source.uriFor("get24DivisionsInfo", 2027).toString().startsWith("https://example.test/svc/get24DivisionsInfo?"));
    }

    @Test
    void 키가_없으면_사용_불가() {
        assertFalse(new DataGoKrSpecialDaySource(" ", "https://x.test").isAvailable());
        assertTrue(source.isAvailable());
    }
}
