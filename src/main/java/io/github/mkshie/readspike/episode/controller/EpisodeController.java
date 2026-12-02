package io.github.mkshie.readspike.episode.controller;

import io.github.mkshie.readspike.episode.dto.EpisodeListResponse;
import io.github.mkshie.readspike.episode.dto.ViewerResponse;
import io.github.mkshie.readspike.episode.service.EpisodeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 회차 API. 회차 목록과 회차 열람(컷 이미지 목록)을 돌려준다.
 * 로그인은 실험 범위가 아니라서 회원은 X-Member-Id 헤더로 구분한다. 헤더가 없으면 비로그인 독자다.
 */
@RestController
public class EpisodeController {

    private static final String MEMBER_HEADER = "X-Member-Id";

    private final EpisodeService episodeService;

    public EpisodeController(EpisodeService episodeService) {
        this.episodeService = episodeService;
    }

    /**
     * 작품의 회차 목록 한 페이지(20개).
     * 로그인한 회원이면 회차마다 읽음 여부, 소장·대여 상태, 최근 읽은 회차 표시가 붙는다.
     *
     * @param page 1부터 시작. 0 이하는 1로 본다
     * @param sort ASC(대소문자 무관)면 1화부터, 그 밖의 값은 모두 DESC(최신 회차부터, 기본)
     */
    @GetMapping("/api/webtoons/{webtoonId}/episodes")
    public EpisodeListResponse episodes(@PathVariable Long webtoonId,
                                        @RequestParam(defaultValue = "1") int page,
                                        @RequestParam(defaultValue = "DESC") String sort,
                                        @RequestHeader(value = MEMBER_HEADER, required = false) Long memberId) {
        return episodeService.getEpisodes(webtoonId, page, sort, memberId);
    }

    /**
     * 회차 하나를 열 때 필요한 정보와 컷 이미지 목록.
     * 이미지 파일은 돌려주지 않고 경로와 크기만 준다.
     */
    @GetMapping("/api/episodes/{episodeId}/viewer")
    public ViewerResponse viewer(@PathVariable Long episodeId,
                                 @RequestHeader(value = MEMBER_HEADER, required = false) Long memberId) {
        return episodeService.getViewer(episodeId, memberId);
    }
}
