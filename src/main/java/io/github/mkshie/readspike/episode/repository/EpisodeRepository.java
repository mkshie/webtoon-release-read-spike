package io.github.mkshie.readspike.episode.repository;

import io.github.mkshie.readspike.episode.entity.Episode;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * episode 테이블 조회.
 */
public interface EpisodeRepository extends JpaRepository<Episode, Long> {

    /**
     * 작품에서 지금까지 공개된 가장 최신 회차 하나(미리보기 포함). 요일별 작품 목록에서 webtoon_publish_day 행마다 한 번씩 부른다.
     * SQL: where webtoon_id = ? and open_at <= ? order by volume_no desc limit 1
     */
    Optional<Episode> findFirstByWebtoonIdAndOpenAtLessThanEqualOrderByVolumeNoDesc(Long webtoonId, LocalDateTime now);

    /**
     * 작품에서 지금까지 공개된 회차를 페이지 단위로 읽는다. 회차 목록에서 쓴다.
     * Page를 돌려주므로 회차를 읽는 쿼리 뒤에 전체 개수를 세는 count 쿼리가 나간다.
     * 다만 읽은 회차 수가 페이지 크기보다 적으면 Spring Data가 전체 개수를 계산할 수 있어 count 쿼리를 생략한다.
     * 2페이지 이후에서 0개가 나왔을 때는 생략하지 않는다.
     * 2페이지부터는 앞 페이지들의 회차 수만큼 건너뛰고 읽는다(OFFSET, 로그에는 limit 20,20처럼 찍힌다).
     */
    Page<Episode> findByWebtoonIdAndOpenAtLessThanEqual(Long webtoonId, LocalDateTime now, Pageable pageable);
}
