package io.github.mkshie.readspike.member.repository;

import io.github.mkshie.readspike.member.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * member 테이블 조회. 기본 메소드(findById)만 쓴다.
 */
public interface MemberRepository extends JpaRepository<Member, Long> {
}
