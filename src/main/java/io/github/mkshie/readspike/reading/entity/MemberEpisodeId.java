package io.github.mkshie.readspike.reading.entity;

import java.io.Serializable;
import java.util.Objects;

/**
 * (member_id, episode_id) 복합 키. EpisodeAccess와 ReadLog가 함께 쓴다.
 * JPA @IdClass는 키 필드 이름이 엔티티의 @Id 필드와 같아야 하고, equals·hashCode로 같은 키인지 비교한다.
 */
public class MemberEpisodeId implements Serializable {

    private Long memberId;
    private Long episodeId;

    protected MemberEpisodeId() {
    }

    public MemberEpisodeId(Long memberId, Long episodeId) {
        this.memberId = memberId;
        this.episodeId = episodeId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof MemberEpisodeId that)) {
            return false;
        }
        return Objects.equals(memberId, that.memberId) && Objects.equals(episodeId, that.episodeId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(memberId, episodeId);
    }
}
