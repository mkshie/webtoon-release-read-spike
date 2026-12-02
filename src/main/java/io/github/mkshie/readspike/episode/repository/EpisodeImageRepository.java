package io.github.mkshie.readspike.episode.repository;

import io.github.mkshie.readspike.episode.entity.EpisodeImage;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * episode_image 테이블 조회.
 */
public interface EpisodeImageRepository extends JpaRepository<EpisodeImage, Long> {

    /** 회차의 컷 이미지를 순서대로 모두 읽는다. 회차 열람에서 쓰고, 쿼리 1개로 컷 전부(1번 작품 최신 회차는 110장)를 가져온다. */
    List<EpisodeImage> findByEpisodeIdOrderBySeqAsc(Long episodeId);
}
