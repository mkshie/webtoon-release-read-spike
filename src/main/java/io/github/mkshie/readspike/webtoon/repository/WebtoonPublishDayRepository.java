package io.github.mkshie.readspike.webtoon.repository;

import io.github.mkshie.readspike.webtoon.entity.WebtoonPublishDay;
import io.github.mkshie.readspike.webtoon.entity.WebtoonPublishDayId;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * webtoon_publish_day 테이블 조회.
 */
public interface WebtoonPublishDayRepository extends JpaRepository<WebtoonPublishDay, WebtoonPublishDayId> {

    /** 그 요일의 webtoon_publish_day 행. 요일별 작품 목록의 시작점이다. */
    List<WebtoonPublishDay> findByDayOfWeek(String dayOfWeek);

    /** 작품 하나의 연재 요일. 작품 정보 응답에 쓴다. */
    List<WebtoonPublishDay> findByWebtoonId(Long webtoonId);
}
