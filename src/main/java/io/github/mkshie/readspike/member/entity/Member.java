package io.github.mkshie.readspike.member.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.LocalDateTime;

/**
 * member 테이블. 회원 한 명.
 * 로그인은 실험 범위가 아니라서 비밀번호 같은 인증 정보는 두지 않는다.
 */
@Entity
public class Member {

    @Id
    @Column(name = "member_id")
    private Long id;

    private String nickname;
    /** 성인 인증을 마친 시각. 인증하지 않은 회원은 null이다. */
    private LocalDateTime adultVerifiedAt;

    protected Member() {
    }

    /** 18세 이용가 작품을 볼 수 있는 회원인지. */
    public boolean isAdultVerified() {
        return adultVerifiedAt != null;
    }

    public Long getId() {
        return id;
    }
}
