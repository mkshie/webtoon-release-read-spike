package io.github.mkshie.readspike.reading.service;

import io.github.mkshie.readspike.common.exception.LoginRequiredException;
import io.github.mkshie.readspike.common.exception.NotFoundException;
import io.github.mkshie.readspike.episode.repository.EpisodeRepository;
import io.github.mkshie.readspike.reading.entity.MemberEpisodeId;
import io.github.mkshie.readspike.reading.entity.ReadLog;
import io.github.mkshie.readspike.reading.repository.ReadLogRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 읽음 기록 서비스.
 * 0단계 일반 버전: 읽음 기록 요청이 올 때마다 read_log에 바로 쓴다.
 * 공개 직후 독자가 몰리면 읽음 기록 요청 수만큼 read_log 쓰기가 그대로 DB로 간다.
 */
@Service
public class ReadLogService {

    private final EpisodeRepository episodeRepository;
    private final ReadLogRepository readLogRepository;

    public ReadLogService(EpisodeRepository episodeRepository, ReadLogRepository readLogRepository) {
        this.episodeRepository = episodeRepository;
        this.readLogRepository = readLogRepository;
    }

    /**
     * 읽음 기록을 남긴다. 쿼리는 처음 읽는 회차면 4개, 다시 읽는 회차면 3개다.
     */
    @Transactional
    public void markRead(Long episodeId, Long memberId) {
        // 로그인하지 않은 독자는 읽음 기록을 남기지 않는다.
        if (memberId == null) {
            throw new LoginRequiredException("읽음 기록은 로그인이 필요합니다");
        }
        // 회원이 member에 있는지, 회차가 공개됐는지는 확인하지 않는다.
        // 없는 회원 번호면 INSERT가 외래 키에 걸려 500이 난다.

        // 1) 회차가 있는지 확인한다. (episode 쿼리 1개)
        if (!episodeRepository.existsById(episodeId)) {
            throw new NotFoundException("회차가 없습니다: " + episodeId);
        }
        LocalDateTime now = LocalDateTime.now();
        // 2) 이 회원이 이 회차를 읽은 기록이 있는지 찾는다. (read_log 쿼리 1개)
        Optional<ReadLog> existing = readLogRepository.findById(new MemberEpisodeId(memberId, episodeId));
        if (existing.isPresent()) {
            // 3-1) 다시 읽은 회차: 읽은 시각만 바꾼다. 트랜잭션이 끝날 때 UPDATE 1개가 나간다.
            existing.get().touch(now);
        } else {
            // 3-2) 처음 읽은 회차: ReadLog는 키(member_id, episode_id)가 이미 들어 있어서,
            //      save()가 새 엔티티가 아니라고 보고 persist 대신 merge를 부른다.
            //      merge가 같은 키의 행을 먼저 조회하므로 2)와 같은 read_log 조회가 한 번 더 나가고,
            //      트랜잭션이 끝날 때 INSERT 1개가 나간다.
            readLogRepository.save(new ReadLog(memberId, episodeId, now));
        }
    }
}
