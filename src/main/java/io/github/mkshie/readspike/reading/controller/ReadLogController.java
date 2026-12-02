package io.github.mkshie.readspike.reading.controller;

import io.github.mkshie.readspike.reading.service.ReadLogService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * 읽음 기록 API.
 * 로그인은 실험 범위가 아니라서 회원은 X-Member-Id 헤더로 구분한다.
 */
@RestController
public class ReadLogController {

    private static final String MEMBER_HEADER = "X-Member-Id";

    private final ReadLogService readLogService;

    public ReadLogController(ReadLogService readLogService) {
        this.readLogService = readLogService;
    }

    /**
     * 읽음 기록을 남긴다. 회원이 회차를 연 뒤 화면이 따로 부르는 API이고, 회차 열람 API는 읽음 기록을 남기지 않는다.
     * 회차 목록의 읽음 표시와 최근 읽은 회차 표시가 이 기록으로 정해진다.
     * 성공하면 본문 없이 204를 돌려준다.
     */
    @PostMapping("/api/episodes/{episodeId}/read")
    public ResponseEntity<Void> read(@PathVariable Long episodeId,
                                     @RequestHeader(value = MEMBER_HEADER, required = false) Long memberId) {
        readLogService.markRead(episodeId, memberId);
        return ResponseEntity.noContent().build();
    }
}
