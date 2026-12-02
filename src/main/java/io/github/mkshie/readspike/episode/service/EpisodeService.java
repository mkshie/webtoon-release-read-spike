package io.github.mkshie.readspike.episode.service;

import io.github.mkshie.readspike.common.exception.AccessDeniedException;
import io.github.mkshie.readspike.common.exception.LoginRequiredException;
import io.github.mkshie.readspike.common.exception.NotFoundException;
import io.github.mkshie.readspike.episode.dto.EpisodeListResponse;
import io.github.mkshie.readspike.episode.dto.ViewerResponse;
import io.github.mkshie.readspike.episode.entity.Episode;
import io.github.mkshie.readspike.episode.repository.EpisodeImageRepository;
import io.github.mkshie.readspike.episode.repository.EpisodeRepository;
import io.github.mkshie.readspike.member.service.AdultCheck;
import io.github.mkshie.readspike.reading.entity.EpisodeAccess;
import io.github.mkshie.readspike.reading.entity.MemberEpisodeId;
import io.github.mkshie.readspike.reading.repository.EpisodeAccessRepository;
import io.github.mkshie.readspike.reading.repository.ReadLogRepository;
import io.github.mkshie.readspike.webtoon.entity.Webtoon;
import io.github.mkshie.readspike.webtoon.repository.WebtoonRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 회차 조회 서비스.
 * 0단계 일반 버전: 회차 목록은 페이지마다 OFFSET으로 읽고, 회차마다 소장·대여 여부와 읽음 여부를 하나씩 조회한다.
 */
@Service
public class EpisodeService {

    /** 회차 목록 한 페이지의 회차 수 */
    private static final int PAGE_SIZE = 20;

    private final WebtoonRepository webtoonRepository;
    private final EpisodeRepository episodeRepository;
    private final EpisodeImageRepository imageRepository;
    private final EpisodeAccessRepository accessRepository;
    private final ReadLogRepository readLogRepository;
    private final AdultCheck adultCheck;

    public EpisodeService(WebtoonRepository webtoonRepository,
                          EpisodeRepository episodeRepository,
                          EpisodeImageRepository imageRepository,
                          EpisodeAccessRepository accessRepository,
                          ReadLogRepository readLogRepository,
                          AdultCheck adultCheck) {
        this.webtoonRepository = webtoonRepository;
        this.episodeRepository = episodeRepository;
        this.imageRepository = imageRepository;
        this.accessRepository = accessRepository;
        this.readLogRepository = readLogRepository;
        this.adultCheck = adultCheck;
    }

    /**
     * 회차 목록 한 페이지를 만든다.
     * 로그인한 회원이 공개된 회차가 20개 이상인 작품의 첫 페이지를 보면 쿼리가 44개 나간다.
     * webtoon 1개 + episode 한 페이지 1개 + episode count 1개 + 최근 읽은 회차(read_log) 1개
     * + 회차마다 read_log 20개 + 회차마다 episode_access 20개.
     * 18세 작품이면 member 조회가 1개 더 붙는다. X-Member-Id 헤더가 없으면 read_log·episode_access 조회가 없어 3개다.
     */
    @Transactional(readOnly = true)
    public EpisodeListResponse getEpisodes(Long webtoonId, int page, String sort, Long memberId) {
        LocalDateTime now = LocalDateTime.now();
        // 1) 작품을 읽는다. 없으면 404. (쿼리 1개)
        Webtoon webtoon = webtoonRepository.findById(webtoonId)
                .orElseThrow(() -> new NotFoundException("작품이 없습니다: " + webtoonId));
        // 18세 작품이면 로그인과 성인 인증을 확인한다. (18세 작품일 때만 member 쿼리 1개)
        adultCheck.verify(webtoon, memberId);

        // 2) 공개된 회차 20개와 전체 개수를 읽는다. (쿼리 2개)
        //    읽은 회차가 20개보다 적으면 count가 생략되어 1개다. 단, 2페이지 이후인데 0개면 count가 나간다.
        Sort.Direction direction = "ASC".equalsIgnoreCase(sort) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Page<Episode> episodes = episodeRepository.findByWebtoonIdAndOpenAtLessThanEqual(
                webtoonId, now, PageRequest.of(Math.max(page, 1) - 1, PAGE_SIZE, Sort.by(direction, "volumeNo")));

        // 3) 이 회원이 이 작품에서 가장 최근에 읽은 회차를 찾는다. (로그인했을 때 쿼리 1개)
        Long recentlyReadEpisodeId = null;
        if (memberId != null) {
            List<Long> recent = readLogRepository.findRecentEpisodeIds(memberId, webtoonId, PageRequest.of(0, 1));
            recentlyReadEpisodeId = recent.isEmpty() ? null : recent.getFirst();
        }

        // 4) 로그인한 회원이면 회차마다 읽음 여부와 소장·대여 상태를 하나씩 조회한다.
        //    20개면 read_log 20번 + episode_access 20번으로 쿼리 40개다. 회차 목록 쿼리 44개 중 40개가 여기서 나온다.
        //    헤더가 없으면 이 단계는 쿼리가 없다.
        List<EpisodeListResponse.Item> items = new ArrayList<>();
        for (Episode episode : episodes) {
            boolean hasReadLog = false;
            String accessType = null;
            if (memberId != null) {
                MemberEpisodeId id = new MemberEpisodeId(memberId, episode.getId());
                hasReadLog = readLogRepository.existsById(id);
                // 대여 기간이 끝난 기록은 없는 것으로 본다.
                accessType = accessRepository.findById(id)
                        .filter(access -> access.isValid(now))
                        .map(EpisodeAccess::getAccessType)
                        .orElse(null);
            }
            items.add(new EpisodeListResponse.Item(
                    episode.getId(),
                    episode.getVolumeNo(),
                    episode.getTitle(),
                    episode.getThumbnailUrl(),
                    episode.getOpenAt(),
                    episode.getFreeOpenAt(),
                    episode.getStarScore(),
                    episode.isCharged(now),
                    hasReadLog,
                    episode.getId().equals(recentlyReadEpisodeId),
                    accessType));
        }
        return new EpisodeListResponse(webtoonId, episodes.getTotalElements(), Math.max(page, 1), PAGE_SIZE,
                episodes.getTotalPages(), items);
    }

    /**
     * 회차 하나를 열 때 필요한 정보와 컷 이미지 목록을 만든다.
     * 무료 회차면 쿼리 3개: episode 1개 + webtoon 1개 + episode_image 1개.
     * 미리보기 회차면 episode_access 조회 1개, 18세 작품이면 member 조회 1개가 더 붙는다.
     */
    @Transactional(readOnly = true)
    public ViewerResponse getViewer(Long episodeId, Long memberId) {
        LocalDateTime now = LocalDateTime.now();
        // 1) 회차를 읽는다. 없거나 아직 공개 전이면 404. (쿼리 1개)
        Episode episode = episodeRepository.findById(episodeId)
                .filter(found -> found.isOpen(now))
                .orElseThrow(() -> new NotFoundException("열람할 수 없는 회차입니다: " + episodeId));
        // 2) 작품은 지연 로딩이라, adultCheck가 이용 연령을 처음 꺼낼 때 webtoon 조회가 나간다. (쿼리 1개)
        Webtoon webtoon = episode.getWebtoon();
        adultCheck.verify(webtoon, memberId);

        // 3) 미리보기 회차면 이 회원이 소장했거나 대여 기간 안인지 확인한다. (미리보기일 때만 쿼리 1개)
        boolean charge = episode.isCharged(now);
        if (charge) {
            if (memberId == null) {
                throw new LoginRequiredException("미리보기 회차는 로그인이 필요합니다");
            }
            Optional<EpisodeAccess> access = accessRepository.findById(new MemberEpisodeId(memberId, episodeId))
                    .filter(found -> found.isValid(now));
            if (access.isEmpty()) {
                throw new AccessDeniedException("소장하거나 대여한 회차가 아닙니다");
            }
        }

        // 4) 컷 이미지 목록을 순서대로 읽는다. (쿼리 1개)
        List<ViewerResponse.Image> images = imageRepository.findByEpisodeIdOrderBySeqAsc(episodeId).stream()
                .map(image -> new ViewerResponse.Image(
                        image.getSeq(), image.getImagePath(), image.getWidth(), image.getHeight()))
                .toList();
        return new ViewerResponse(episode.getId(), webtoon.getId(), webtoon.getTitle(), episode.getVolumeNo(),
                episode.getTitle(), charge, images);
    }
}
