package io.github.mkshie.readspike.reading.repository;

import io.github.mkshie.readspike.reading.entity.MemberEpisodeId;
import io.github.mkshie.readspike.reading.entity.ReadLog;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * read_log 테이블 조회.
 * 0단계는 기본 메소드(existsById, findById, save)로 회차 하나씩 조회하거나 쓴다.
 */
public interface ReadLogRepository extends JpaRepository<ReadLog, MemberEpisodeId> {

    /**
     * 회원이 이 작품에서 읽은 회차의 episode_id를 최근에 읽은 순서로 돌려준다. 회차 목록의 최근 읽은 회차 표시에 쓴다.
     * read_log에는 webtoon_id가 없어서 episode와 조인해 이 작품의 회차만 남긴다.
     * 부르는 쪽이 PageRequest.of(0, 1)을 넘겨 맨 앞 하나만 가져온다.
     */
    @Query("""
            select r.episodeId from ReadLog r, Episode e
            where e.id = r.episodeId and r.memberId = :memberId and e.webtoon.id = :webtoonId
            order by r.readAt desc
            """)
    List<Long> findRecentEpisodeIds(@Param("memberId") Long memberId, @Param("webtoonId") Long webtoonId, Pageable pageable);
}
