package io.github.mkshie.readspike.webtoon.entity;

import java.io.Serializable;
import java.util.Objects;

/**
 * (작품 번호, 요일) 복합 키.
 * JPA @IdClass는 키 필드 이름이 엔티티의 @Id 필드와 같아야 하고, equals·hashCode로 같은 키인지 비교한다.
 */
public class WebtoonPublishDayId implements Serializable {

    private Long webtoonId;
    private String dayOfWeek;

    protected WebtoonPublishDayId() {
    }

    public WebtoonPublishDayId(Long webtoonId, String dayOfWeek) {
        this.webtoonId = webtoonId;
        this.dayOfWeek = dayOfWeek;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof WebtoonPublishDayId that)) {
            return false;
        }
        return Objects.equals(webtoonId, that.webtoonId) && Objects.equals(dayOfWeek, that.dayOfWeek);
    }

    @Override
    public int hashCode() {
        return Objects.hash(webtoonId, dayOfWeek);
    }
}
