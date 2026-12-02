package io.github.mkshie.readspike.webtoon.repository;

import io.github.mkshie.readspike.webtoon.entity.Webtoon;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * webtoon 테이블 조회. 기본 메소드(findById)만 쓴다.
 */
public interface WebtoonRepository extends JpaRepository<Webtoon, Long> {
}
