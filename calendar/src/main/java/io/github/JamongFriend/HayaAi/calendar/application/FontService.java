package io.github.JamongFriend.HayaAi.calendar.application;

import org.springframework.stereotype.Service;

import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 고를 수 있는 글꼴 목록. 윈도우 기본 글꼴과 사용자가 받아서 설치한 글꼴이 모두 나온다.
 *
 * 서버에서 읽는 이유: 브라우저에서 글꼴 목록을 얻으려면(Local Font Access) 크롬 계열만 되고 권한 허용도 필요하다.
 * 이 앱은 서버와 화면이 같은 PC 에서만 돌아서(127.0.0.1) 서버가 보는 글꼴이 곧 화면이 쓸 수 있는 글꼴이다.
 */
@Service
public class FontService {

    /** 자바가 만든 가상 글꼴. 실제로 설치된 글꼴이 아니라 화면(CSS)에서 쓸 수 없다 */
    private static final Set<String> LOGICAL_FONTS =
            Set.of(Font.DIALOG, Font.DIALOG_INPUT, Font.SANS_SERIF, Font.SERIF, Font.MONOSPACED);

    /**
     * 한글 글꼴 먼저, 그 안에서는 이름순. 글자가 아니라 기호만 있는 글꼴(Wingdings 등)은 뺀다.
     * 목록은 자바가 처음 읽을 때 기억해 둔다 → 앱을 켠 뒤 설치한 글꼴은 다시 시작해야 나온다.
     */
    public List<InstalledFont> installedFonts() {
        String[] names = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames(Locale.KOREAN);
        return Arrays.stream(names)
                .filter(name -> !LOGICAL_FONTS.contains(name))
                .map(name -> new Font(name, Font.PLAIN, 12))
                .filter(font -> font.canDisplay('가') || font.canDisplay('A'))
                .map(font -> new InstalledFont(font.getName(), font.canDisplay('가')))
                .sorted(Comparator.comparing(InstalledFont::korean).reversed().thenComparing(InstalledFont::name))
                .toList();
    }
}
