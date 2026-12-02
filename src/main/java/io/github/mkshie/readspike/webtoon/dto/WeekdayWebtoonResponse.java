package io.github.mkshie.readspike.webtoon.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 요일별 작품 목록의 작품 한 칸. GET /api/webtoons/weekday
 *
 * @param lastVolumeNo 지금까지 공개된 가장 최신 회차 번호(미리보기 포함). 공개된 회차가 없으면 null
 * @param lastOpenedAt 그 최신 회차가 공개된 시각. 업데이트순 정렬 기준이다
 * @param up           최근 24시간 안에 새 회차가 올라왔는지. 목록의 UP 표시다
 * @param adult        18세 이용가 작품인지
 */
public record WeekdayWebtoonResponse(
        Long webtoonId,
        String title,
        String author,
        String thumbnailUrl,
        String genre,
        String ageRating,
        BigDecimal starScore,
        long viewCount,
        long favoriteCount,
        Integer lastVolumeNo,
        LocalDateTime lastOpenedAt,
        boolean up,
        boolean adult
) {
}
