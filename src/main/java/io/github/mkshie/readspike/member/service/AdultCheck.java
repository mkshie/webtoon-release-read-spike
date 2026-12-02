package io.github.mkshie.readspike.member.service;

import io.github.mkshie.readspike.common.exception.AccessDeniedException;
import io.github.mkshie.readspike.common.exception.LoginRequiredException;
import io.github.mkshie.readspike.member.entity.Member;
import io.github.mkshie.readspike.member.repository.MemberRepository;
import io.github.mkshie.readspike.webtoon.entity.Webtoon;
import org.springframework.stereotype.Component;

/**
 * 18세 이용가 작품을 보려는 독자가 로그인했고 성인 인증을 마쳤는지 확인한다.
 * 회차 목록(EpisodeService.getEpisodes)과 회차 열람(EpisodeService.getViewer)에서 부른다.
 * 18세 작품이 아니면 member를 조회하지 않는다. 18세 작품이고 회원 번호가 있으면 member 조회가 1개 나간다.
 * 회차 열람처럼 작품이 지연 로딩 상태로 넘어오면, 이용 연령을 꺼내는 순간 webtoon 조회가 1개 나간다.
 */
@Component
public class AdultCheck {

    private final MemberRepository memberRepository;

    public AdultCheck(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    /**
     * @throws LoginRequiredException 18세 작품인데 회원 번호가 없거나 그 회원이 없을 때
     * @throws AccessDeniedException  회원이 성인 인증을 하지 않았을 때
     */
    public void verify(Webtoon webtoon, Long memberId) {
        if (!webtoon.isAdultOnly()) {
            return;
        }
        if (memberId == null) {
            throw new LoginRequiredException("로그인이 필요한 작품입니다");
        }
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new LoginRequiredException("회원 정보를 찾을 수 없습니다"));
        if (!member.isAdultVerified()) {
            throw new AccessDeniedException("성인 인증이 필요한 작품입니다");
        }
    }
}
