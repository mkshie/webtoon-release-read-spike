package io.github.mkshie.readspike.webtoon.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/**
 * genre 테이블. 장르는 10개뿐이다.
 * 같은 트랜잭션에서 한 번 읽은 장르는 다시 조회하지 않아서, 요일별 작품 목록에서도 장르 조회는 요청당 최대 10번이다.
 */
@Entity
public class Genre {

    @Id
    @Column(name = "genre_id")
    private Integer id;

    private String name;

    protected Genre() {
    }

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
