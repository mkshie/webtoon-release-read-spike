package io.github.mkshie.readspike.webtoon.controller;

import io.github.mkshie.readspike.webtoon.dto.WebtoonInfoResponse;
import io.github.mkshie.readspike.webtoon.dto.WeekdayWebtoonResponse;
import io.github.mkshie.readspike.webtoon.service.WebtoonService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 작품 API. 요일별 작품 목록과 작품 하나의 정보를 돌려준다.
 * 둘 다 회원마다 달라지는 값이 없어서 X-Member-Id 헤더를 받지 않는다.
 */
@RestController
@RequestMapping("/api/webtoons")
public class WebtoonController {

    private final WebtoonService webtoonService;

    public WebtoonController(WebtoonService webtoonService) {
        this.webtoonService = webtoonService;
    }

    /**
     * 요일별 작품 목록. 응답은 {요일: 작품 목록} 형태다.
     *
     * @param day   MONDAY ~ SUNDAY. 없으면 일곱 요일을 모두 돌려준다
     * @param order user(관심순, 기본), update(업데이트순), star(별점순), view(조회순)
     */
    @GetMapping("/weekday")
    public Map<String, List<WeekdayWebtoonResponse>> weekday(
            @RequestParam(required = false) String day,
            @RequestParam(defaultValue = "user") String order) {
        return webtoonService.getWeekdayList(day, order);
    }

    /** 작품 하나의 정보(제목, 작가, 장르, 연재 요일 등). 회차 목록 화면 위쪽에 쓴다. */
    @GetMapping("/{webtoonId}")
    public WebtoonInfoResponse webtoon(@PathVariable Long webtoonId) {
        return webtoonService.getWebtoon(webtoonId);
    }
}
