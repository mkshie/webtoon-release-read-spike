package io.github.mkshie.readspike.reading.repository;

import io.github.mkshie.readspike.reading.entity.EpisodeAccess;
import io.github.mkshie.readspike.reading.entity.MemberEpisodeId;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * episode_access 테이블 조회.
 * 0단계는 기본 메소드(findById)로 회차 하나씩 조회한다.
 */
public interface EpisodeAccessRepository extends JpaRepository<EpisodeAccess, MemberEpisodeId> {
}
