package io.github.mkshie.readspike.episode.entity;

import io.github.mkshie.readspike.webtoon.entity.Webtoon;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * episode 테이블. 회차 하나.
 * 회차는 open_at에 미리보기(유료)로 먼저 열리고, free_open_at이 되면 무료로 바뀐다.
 */
@Entity
public class Episode {

    @Id
    @Column(name = "episode_id")
    private Long id;

    /** 지연 로딩: 작품 필드를 처음 꺼낼 때 webtoon 조회가 나간다. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "webtoon_id")
    private Webtoon webtoon;

    /** 회차 번호(1화, 2화 …). 회차 목록 정렬 기준 */
    private int volumeNo;
    private String title;
    private String thumbnailUrl;
    /** 공개 시각. 이때부터 미리보기로 열린다 */
    private LocalDateTime openAt;
    /** 무료로 바뀌는 시각 */
    private LocalDateTime freeOpenAt;
    private BigDecimal starScore;

    protected Episode() {
    }

    /** 공개 시각이 지나 열람할 수 있는 회차인지. */
    public boolean isOpen(LocalDateTime now) {
        return !openAt.isAfter(now);
    }

    /** 아직 무료가 아니라서 소장·대여가 필요한 미리보기 회차인지. */
    public boolean isCharged(LocalDateTime now) {
        return freeOpenAt.isAfter(now);
    }

    public Long getId() {
        return id;
    }

    public Webtoon getWebtoon() {
        return webtoon;
    }

    public int getVolumeNo() {
        return volumeNo;
    }

    public String getTitle() {
        return title;
    }

    public String getThumbnailUrl() {
        return thumbnailUrl;
    }

    public LocalDateTime getOpenAt() {
        return openAt;
    }

    public LocalDateTime getFreeOpenAt() {
        return freeOpenAt;
    }

    public BigDecimal getStarScore() {
        return starScore;
    }
}
