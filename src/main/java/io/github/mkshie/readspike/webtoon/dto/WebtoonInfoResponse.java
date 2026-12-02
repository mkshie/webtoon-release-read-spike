package io.github.mkshie.readspike.webtoon.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 작품 정보 응답. GET /api/webtoons/{webtoonId}
 *
 * @param genre        장르 이름
 * @param ageRating    이용 연령: ALL, 12, 15, 18
 * @param serialStatus 연재 상태. 가짜 데이터는 모두 "연재"다
 * @param publishDays  연재 요일. 두 요일에 연재하는 작품은 두 개다
 */
public record WebtoonInfoResponse(
        Long webtoonId,
        String title,
        String author,
        String thumbnailUrl,
        String genre,
        String ageRating,
        String serialStatus,
        BigDecimal starScore,
        long favoriteCount,
        List<String> publishDays
) {
}
