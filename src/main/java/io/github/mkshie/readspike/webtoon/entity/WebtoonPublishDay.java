package io.github.mkshie.readspike.webtoon.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/**
 * webtoon_publish_day 테이블. 작품이 연재되는 요일.
 * 한 작품이 두 요일에 연재되면 행이 두 개다. 요일별 작품 목록은 이 테이블에서 시작한다.
 */
@Entity
@IdClass(WebtoonPublishDayId.class)
public class WebtoonPublishDay {

    @Id
    @Column(name = "webtoon_id")
    private Long webtoonId;

    /** MONDAY ~ SUNDAY */
    @Id
    private String dayOfWeek;

    /**
     * 작품. 지연 로딩이라 getId()로는 조회가 나가지 않고, getTitle() 같은 작품 필드를 처음 꺼낼 때 webtoon 조회가 하나 나간다.
     * 요일별 작품 목록에서 작품 118개를 돌면 이 조회가 118번 나간다.
     * webtoon_id 컬럼 값은 키 필드(webtoonId)로만 넣는다. 이 연관은 같은 컬럼을 읽기만 한다.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "webtoon_id", insertable = false, updatable = false)
    private Webtoon webtoon;

    protected WebtoonPublishDay() {
    }

    public Long getWebtoonId() {
        return webtoonId;
    }

    public String getDayOfWeek() {
        return dayOfWeek;
    }

    public Webtoon getWebtoon() {
        return webtoon;
    }
}
