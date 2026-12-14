package io.github.JamongFriend.HayaAi.calendar.domain.specialday;

import jakarta.persistence.*;

import java.time.LocalDate;

/**
 * 특일 하루 (대한민국 공휴일, 24절기). 공공데이터 API 에서 받아 연도 단위로 저장해 둔 사본이다.
 *
 * 하루에 둘 이상일 수 있어서(예: 2025-05-05 어린이날 + 부처님오신날) 날짜가 아닌 id 를 키로 둔다.
 * 사용자가 고치는 값이 아니라서 변경 메서드가 없다 (연도째 지우고 다시 받는다).
 */
@Entity
@Table(indexes = @Index(name = "idx_special_day_date", columnList = "date"))
public class SpecialDay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false, length = 50)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SpecialDayKind kind;

    protected SpecialDay() {
    }

    public SpecialDay(LocalDate date, String name, SpecialDayKind kind) {
        if (date == null) {
            throw new IllegalArgumentException("날짜는 필수입니다");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("특일 이름은 필수입니다");
        }
        if (kind == null) {
            throw new IllegalArgumentException("특일 종류는 필수입니다");
        }
        this.date = date;
        this.name = name.strip();
        this.kind = kind;
    }

    public Long getId() { return id; }
    public LocalDate getDate() { return date; }
    public String getName() { return name; }
    public SpecialDayKind getKind() { return kind; }

    @Override
    public String toString() {
        return date + " " + name + " (" + kind + ")";
    }
}
