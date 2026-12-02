package io.github.mkshie.readspike.episode.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 회차 목록 응답. GET /api/webtoons/{webtoonId}/episodes
 *
 * @param totalCount 지금까지 공개된 회차 수(미리보기 포함)
 * @param episodes   이번 페이지의 회차들
 */
public record EpisodeListResponse(
        Long webtoonId,
        long totalCount,
        int page,
        int pageSize,
        int totalPages,
        List<Item> episodes
) {

    /**
     * 회차 목록의 한 줄.
     *
     * @param openAt          공개 시각. 이때부터 미리보기(유료)로 열린다
     * @param freeOpenAt      무료로 바뀌는 시각
     * @param charge          지금 미리보기(유료) 회차인지. freeOpenAt이 아직 안 왔으면 true
     * @param hasReadLog      이 회원이 읽은 회차인지. 비로그인이면 false
     * @param recentlyReadLog 이 회원이 이 작품에서 가장 최근에 읽은 회차인지
     * @param accessType      이 회원의 소장·대여 상태(OWN, RENT). 없거나 대여 기간이 끝났으면 null
     */
    public record Item(
            Long episodeId,
            int volumeNo,
            String title,
            String thumbnailUrl,
            LocalDateTime openAt,
            LocalDateTime freeOpenAt,
            BigDecimal starScore,
            boolean charge,
            boolean hasReadLog,
            boolean recentlyReadLog,
            String accessType
    ) {
    }
}
