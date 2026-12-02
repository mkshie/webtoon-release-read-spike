package io.github.mkshie.readspike.reading.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import java.time.LocalDateTime;

/**
 * read_log 테이블. 회원이 어떤 회차를 마지막으로 읽은 시각.
 * 기본 키가 (member_id, episode_id)라서 같은 회차를 다시 읽으면 새 행이 생기지 않고 read_at만 바뀐다.
 */
@Entity
@IdClass(MemberEpisodeId.class)
public class ReadLog {

    @Id
    private Long memberId;

    @Id
    private Long episodeId;

    /** 마지막으로 읽은 시각. 회차 목록의 최근 읽은 회차는 이 값이 가장 늦은 기록이다. */
    private LocalDateTime readAt;

    protected ReadLog() {
    }

    /** 처음 읽은 회차의 기록을 만든다. */
    public ReadLog(Long memberId, Long episodeId, LocalDateTime readAt) {
        this.memberId = memberId;
        this.episodeId = episodeId;
        this.readAt = readAt;
    }

    /** 같은 회차를 다시 읽었을 때 읽은 시각만 바꾼다. 트랜잭션이 끝날 때 변경 감지로 UPDATE가 나간다. */
    public void touch(LocalDateTime now) {
        this.readAt = now;
    }
}
