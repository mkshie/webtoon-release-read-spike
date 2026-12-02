package io.github.mkshie.readspike.reading.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import java.time.LocalDateTime;

/**
 * episode_access 테이블. 회원이 미리보기(유료) 회차를 소장(OWN)하거나 대여(RENT)한 기록.
 * 기본 키가 (member_id, episode_id)라서 한 회원은 한 회차에 기록이 하나뿐이다.
 */
@Entity
@IdClass(MemberEpisodeId.class)
public class EpisodeAccess {

    @Id
    private Long memberId;

    @Id
    private Long episodeId;

    /** OWN(소장) 또는 RENT(대여) */
    private String accessType;
    /** 대여가 끝나는 시각. 소장은 null이다. */
    private LocalDateTime expiresAt;

    protected EpisodeAccess() {
    }

    /** 지금 열람할 수 있는 기록인지. 소장이거나 대여 기간이 남아 있으면 true다. */
    public boolean isValid(LocalDateTime now) {
        return expiresAt == null || expiresAt.isAfter(now);
    }

    public String getAccessType() {
        return accessType;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }
}
