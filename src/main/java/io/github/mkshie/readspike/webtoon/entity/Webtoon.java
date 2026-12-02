package io.github.mkshie.readspike.webtoon.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;

/**
 * webtoon 테이블. 작품 하나.
 * 0단계에는 최신 회차 번호나 마지막 공개 시각 같은 요약 컬럼이 없어서,
 * 요일별 작품 목록은 작품마다 episode를 따로 조회해 최신 회차를 찾는다.
 */
@Entity
public class Webtoon {

    @Id
    @Column(name = "webtoon_id")
    private Long id;

    /** 지연 로딩: getGenre().getName()을 처음 부를 때 genre 조회가 나간다. 같은 요청에서 이미 읽은 장르면 나가지 않는다. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "genre_id")
    private Genre genre;

    private String title;
    private String author;
    private String thumbnailUrl;
    /** 이용 연령: ALL, 12, 15, 18 */
    private String ageRating;
    private String serialStatus;
    /** 별점. 별점순 정렬 기준 */
    private BigDecimal starScore;
    /** 조회 수. 조회순 정렬 기준 */
    private long viewCount;
    /** 관심 수. 요일별 작품 목록의 기본 정렬(관심순) 기준 */
    private long favoriteCount;

    protected Webtoon() {
    }

    /** 18세 이용가 작품인지. true면 회차 목록과 회차 열람에서 로그인과 성인 인증을 확인한다. */
    public boolean isAdultOnly() {
        return "18".equals(ageRating);
    }

    public Long getId() {
        return id;
    }

    public Genre getGenre() {
        return genre;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public String getThumbnailUrl() {
        return thumbnailUrl;
    }

    public String getAgeRating() {
        return ageRating;
    }

    public String getSerialStatus() {
        return serialStatus;
    }

    public BigDecimal getStarScore() {
        return starScore;
    }

    public long getViewCount() {
        return viewCount;
    }

    public long getFavoriteCount() {
        return favoriteCount;
    }
}
