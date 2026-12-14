package io.github.JamongFriend.HayaAi.calendar.infrastructure;

import io.github.JamongFriend.HayaAi.calendar.application.SpecialDaySource;
import io.github.JamongFriend.HayaAi.calendar.domain.specialday.SpecialDayKind;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 특일 출처: 공공데이터포털 "한국천문연구원_특일 정보" API. 활용신청 하나로 아래 기능을 모두 쓴다.
 *   - getRestDeInfo      공휴일     → HOLIDAY
 *   - get24DivisionsInfo 24절기     → SOLAR_TERM
 * 한 해를 받을 때 기능마다 한 번씩 부른다. 하나라도 실패하면 전체 실패 (반쪽짜리 해를 저장하지 않게).
 *
 * 키: calendar.special-day.api-key (환경변수/.env 의 HOLIDAY_API_KEY). 비어 있으면 isAvailable() = false → 호출하지 않는다.
 *
 * 응답 형식의 특이점 (그래서 JsonNode 로 직접 읽는다)
 *   - 결과가 1개면 item 이 배열이 아니라 객체, 0개면 items 가 빈 문자열
 *   - 키 오류 등은 _type=json 을 줘도 XML 로 온다 → JSON 이 아니면 실패로 처리
 *   - locdate 는 20261225 같은 숫자
 */
@Component
public class DataGoKrSpecialDaySource implements SpecialDaySource {

    private static final Logger log = LoggerFactory.getLogger(DataGoKrSpecialDaySource.class);

    private static final String DEFAULT_BASE_URL = "https://apis.data.go.kr/B090041/openapi/service/SpcdeInfoService";
    private static final DateTimeFormatter LOCDATE = DateTimeFormatter.BASIC_ISO_DATE;

    /** 종류별 API 기능 이름 */
    private static final Map<SpecialDayKind, String> OPERATIONS = new EnumMap<>(Map.of(
            SpecialDayKind.HOLIDAY, "getRestDeInfo",
            SpecialDayKind.SOLAR_TERM, "get24DivisionsInfo"));

    private final String apiKey;
    private final String baseUrl;
    private final RestClient client;
    private final JsonMapper json = JsonMapper.builder().build();

    public DataGoKrSpecialDaySource(@Value("${calendar.special-day.api-key:}") String apiKey,
                                    @Value("${calendar.special-day.base-url:" + DEFAULT_BASE_URL + "}") String baseUrl) {
        this.apiKey = apiKey == null ? "" : apiKey.strip();
        this.baseUrl = baseUrl;
        // 응답이 늦어도 달력 요청이 오래 붙잡히지 않게 시간 제한을 둔다
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.client = RestClient.builder().requestFactory(factory).build();
        if (this.apiKey.isEmpty()) {
            log.info("HOLIDAY_API_KEY 가 없어서 공휴일·절기를 받아 오지 않습니다 (달력은 그것 없이 동작)");
        }
    }

    @Override
    public boolean isAvailable() {
        return !apiKey.isEmpty();
    }

    @Override
    public List<Entry> fetchYear(int year) {
        List<Entry> all = new ArrayList<>();
        OPERATIONS.forEach((kind, operation) -> all.addAll(parse(call(operation, year), kind)));
        return all;
    }

    private String call(String operation, int year) {
        try {
            return client.get().uri(uriFor(operation, year)).retrieve().body(String.class);
        } catch (RestClientException e) {
            throw new SpecialDaySourceException("특일 정보 API(" + operation + ") 호출 실패: " + e.getMessage(), e);
        }
    }

    /**
     * 포털은 "인코딩 키"와 "디코딩 키"를 함께 준다. 어느 쪽을 넣어도 되게:
     * % 가 있으면 이미 인코딩된 키로 보고 그대로, 아니면 직접 인코딩한다 ('+', '/', '=' 가 섞여 있어서).
     * URI 를 문자열로 완성해서 넘겨 RestClient 가 한 번 더 인코딩하지 않게 한다.
     */
    URI uriFor(String operation, int year) {
        String key = apiKey.contains("%") ? apiKey : URLEncoder.encode(apiKey, StandardCharsets.UTF_8);
        return URI.create(baseUrl + "/" + operation + "?serviceKey=" + key + "&solYear=" + year + "&numOfRows=100&_type=json");
    }

    List<Entry> parse(String body, SpecialDayKind kind) {
        JsonNode root;
        try {
            root = json.readTree(body == null ? "" : body);
        } catch (JacksonException e) {
            throw new SpecialDaySourceException("특일 정보 API 응답이 JSON 이 아닙니다 (서비스 키를 확인하세요): " + abbreviate(body));
        }
        JsonNode header = root.path("response").path("header");
        String code = header.path("resultCode").asString("");
        if (!"00".equals(code)) {
            throw new SpecialDaySourceException("특일 정보 API 오류 " + code + ": " + header.path("resultMsg").asString(""));
        }

        JsonNode item = root.path("response").path("body").path("items").path("item");
        List<JsonNode> items = new ArrayList<>();
        if (item.isArray()) {
            item.forEach(items::add);
        } else if (item.isObject()) {
            items.add(item);
        }

        List<Entry> entries = new ArrayList<>();
        for (JsonNode node : items) {
            LocalDate date = LocalDate.parse(node.path("locdate").asString(), LOCDATE);
            entries.add(new Entry(date, node.path("dateName").asString().strip(), kind));
        }
        return entries;
    }

    private static String abbreviate(String s) {
        if (s == null) return "(빈 응답)";
        String one = s.replaceAll("\\s+", " ");
        return one.length() > 200 ? one.substring(0, 200) + "…" : one;
    }
}
