package io.github.mkshie.readspike.episode.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/**
 * episode_image 테이블. 회차의 컷 이미지 한 장.
 * 가짜 데이터에서는 작품마다 최근 5회차에만 60~120장이 있고, 나머지 회차는 0장이다.
 * 열람할 때 컷 순서대로 한 번에 읽는다.
 */
@Entity
public class EpisodeImage {

    @Id
    @Column(name = "image_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "episode_id")
    private Episode episode;

    /** 회차 안에서의 컷 순서(1부터) */
    private int seq;
    private String imagePath;
    /** 이미지 크기(px). 화면이 이미지를 받기 전에 자리를 잡아 두는 데 쓴다 */
    private int width;
    private int height;

    protected EpisodeImage() {
    }

    public int getSeq() {
        return seq;
    }

    public String getImagePath() {
        return imagePath;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }
}
