package io.github.mkshie.readspike.webtoon.service;

import io.github.mkshie.readspike.common.exception.NotFoundException;
import io.github.mkshie.readspike.episode.entity.Episode;
import io.github.mkshie.readspike.episode.repository.EpisodeRepository;
import io.github.mkshie.readspike.webtoon.dto.WebtoonInfoResponse;
import io.github.mkshie.readspike.webtoon.dto.WeekdayWebtoonResponse;
import io.github.mkshie.readspike.webtoon.entity.Webtoon;
import io.github.mkshie.readspike.webtoon.entity.WebtoonPublishDay;
import io.github.mkshie.readspike.webtoon.repository.WebtoonPublishDayRepository;
import io.github.mkshie.readspike.webtoon.repository.WebtoonRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 작품 조회 서비스.
 * 0단계 일반 버전: 요청마다 작품을 하나씩 읽고 작품마다 최신 회차를 조회한다. 장르는 처음 나올 때만 조회한다.
 * 모든 독자에게 같은 결과인데도 캐시 없이 요청마다 다시 만든다.
 */
@Service
public class WebtoonService {

    private final WebtoonRepository webtoonRepository;
    private final WebtoonPublishDayRepository publishDayRepository;
    private final EpisodeRepository episodeRepository;

    public WebtoonService(WebtoonRepository webtoonRepository,
                          WebtoonPublishDayRepository publishDayRepository,
                          EpisodeRepository episodeRepository) {
        this.webtoonRepository = webtoonRepository;
        this.publishDayRepository = publishDayRepository;
        this.episodeRepository = episodeRepository;
    }

    /**
     * 요일별 작품 목록을 만든다.
     * 요일 하나에 작품이 118개면 쿼리가 247개 나간다.
     * webtoon_publish_day 1개 + webtoon 118개 + episode 118개(작품마다 최신 회차) + genre 최대 10개.
     * 작품마다 episode, webtoon 순서로 나가고, 처음 나온 장르면 genre가 뒤따른다.
     * day 없이 일곱 요일 전부를 부르면 episode는 webtoon_publish_day 행마다(824개) 나가고,
     * 두 요일에 연재하는 작품의 webtoon은 한 번만 읽는다(800개).
     */
    @Transactional(readOnly = true)
    public Map<String, List<WeekdayWebtoonResponse>> getWeekdayList(String day, String order) {
        LocalDateTime now = LocalDateTime.now();
        // 1) 그 요일의 webtoon_publish_day 행을 읽는다. 요일이 없으면 일곱 요일 전부. (쿼리 1개)
        List<WebtoonPublishDay> publishDays = (day == null)
                ? publishDayRepository.findAll()
                : publishDayRepository.findByDayOfWeek(day);

        Map<String, List<WeekdayWebtoonResponse>> result = new LinkedHashMap<>();
        for (WebtoonPublishDay publishDay : publishDays) {
            // 2) 작품 프록시만 받는다. 여기와 아래 getId()에서는 쿼리가 나가지 않고,
            //    4)에서 getTitle()을 부를 때 webtoon 조회가 나간다. (작품마다 1개)
            Webtoon webtoon = publishDay.getWebtoon();
            // 3) 지금까지 공개된 가장 최신 회차를 찾는다. webtoon에 요약 컬럼이 없어서
            //    episode를 따로 조회한다. (webtoon_publish_day 행마다 1개. 일곱 요일 전부면 두 요일에 연재하는 작품은 2개)
            Optional<Episode> latest = episodeRepository
                    .findFirstByWebtoonIdAndOpenAtLessThanEqualOrderByVolumeNoDesc(webtoon.getId(), now);
            LocalDateTime lastOpenedAt = latest.map(Episode::getOpenAt).orElse(null);
            // 최근 24시간 안에 새 회차가 올라왔으면 목록에 UP을 표시한다.
            boolean up = lastOpenedAt != null && lastOpenedAt.isAfter(now.minusHours(24));

            // 4) 응답을 만들며 webtoon.getTitle()에서 작품을, webtoon.getGenre().getName()에서 장르를 지연 로딩한다.
            //    같은 트랜잭션에서 한 번 읽은 장르는 다시 조회하지 않아서 장르 조회는 최대 10개다.
            result.computeIfAbsent(publishDay.getDayOfWeek(), key -> new ArrayList<>())
                    .add(new WeekdayWebtoonResponse(
                            webtoon.getId(),
                            webtoon.getTitle(),
                            webtoon.getAuthor(),
                            webtoon.getThumbnailUrl(),
                            webtoon.getGenre().getName(),
                            webtoon.getAgeRating(),
                            webtoon.getStarScore(),
                            webtoon.getViewCount(),
                            webtoon.getFavoriteCount(),
                            latest.map(Episode::getVolumeNo).orElse(null),
                            lastOpenedAt,
                            up,
                            webtoon.isAdultOnly()));
        }
        // 5) 정렬은 DB가 아니라 메모리에서 한다.
        result.values().forEach(list -> list.sort(comparator(order)));
        return result;
    }

    /**
     * 작품 하나의 정보를 만든다. 쿼리 3개: webtoon 1개 + webtoon_publish_day 1개 + genre 1개.
     */
    @Transactional(readOnly = true)
    public WebtoonInfoResponse getWebtoon(Long webtoonId) {
        // 작품을 읽는다. 없으면 404. (쿼리 1개)
        Webtoon webtoon = webtoonRepository.findById(webtoonId)
                .orElseThrow(() -> new NotFoundException("작품이 없습니다: " + webtoonId));
        // 연재 요일을 읽는다. (쿼리 1개)
        List<String> days = publishDayRepository.findByWebtoonId(webtoonId).stream()
                .map(WebtoonPublishDay::getDayOfWeek)
                .toList();
        // 장르 이름은 webtoon.getGenre().getName()에서 지연 로딩된다. (쿼리 1개)
        return new WebtoonInfoResponse(
                webtoon.getId(),
                webtoon.getTitle(),
                webtoon.getAuthor(),
                webtoon.getThumbnailUrl(),
                webtoon.getGenre().getName(),
                webtoon.getAgeRating(),
                webtoon.getSerialStatus(),
                webtoon.getStarScore(),
                webtoon.getFavoriteCount(),
                days);
    }

    /**
     * 요일별 작품 목록 정렬 기준.
     * update: 최신 회차 공개 시각이 늦은 순(공개된 회차가 없는 작품은 맨 뒤),
     * star: 별점 높은 순, view: 조회 수 많은 순, 그 밖(user): 관심 수 많은 순.
     * 값이 같으면 webtoon_publish_day를 읽어 온 순서 그대로다(List.sort는 안정 정렬이다).
     */
    private Comparator<WeekdayWebtoonResponse> comparator(String order) {
        return switch (order == null ? "user" : order) {
            case "update" -> Comparator.comparing(WeekdayWebtoonResponse::lastOpenedAt,
                    Comparator.nullsLast(Comparator.reverseOrder()));
            case "star" -> Comparator.comparing(WeekdayWebtoonResponse::starScore).reversed();
            case "view" -> Comparator.comparingLong(WeekdayWebtoonResponse::viewCount).reversed();
            default -> Comparator.comparingLong(WeekdayWebtoonResponse::favoriteCount).reversed();
        };
    }
}
