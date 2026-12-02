package io.github.mkshie.readspike.seed;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

/**
 * 실험용 가짜 데이터를 만든다. 규모는 실제 웹툰 서비스의 웹 화면에서 확인한 숫자에 맞췄다.
 * <ul>
 *   <li>작품 800개, 요일당 117~119개, 24개 작품은 두 요일에 연재</li>
 *   <li>회차는 작품당 20~653개, 1번 작품이 가장 인기 있고 회차가 653개</li>
 *   <li>작품마다 최근 5회차에만 컷 이미지 60~120장을 둔다(1번 작품의 최근 3회차는 110장)</li>
 *   <li>모든 회차는 미리보기로 열리고 14일 뒤 무료로 바뀐다. 1번 작품은 1분 전에 새 회차가 올라왔다</li>
 * </ul>
 * 같은 결과가 나오도록 난수 시드를 고정한다.
 * <p>
 * 시각은 모두 seed를 실행한 시각 기준이다. 그래서 시간이 지나면 같은 데이터가 다르게 보인다.
 * 3일 뒤에는 대여가 전부 끝나고, 7일 뒤에는 미리보기가 작품마다 1개, 14일 뒤에는 0개가 된다.
 */
@Component
@Profile("seed")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private static final String[] DAYS = {"MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"};
    private static final String[] GENRES = {"판타지", "무협/사극", "로맨스", "액션", "드라마", "일상", "개그", "스릴러", "감성", "스포츠"};
    private static final int BATCH = 5000;
    private static final int HOT_WEBTOON_EPISODES = 653;
    private static final int IMAGE_EPISODES_PER_WEBTOON = 5;

    private final JdbcTemplate jdbc;
    private final DataSource dataSource;
    private final int webtoonCount;
    private final int memberCount;
    private final int accessCount;
    private final int readLogCount;

    private final Random random = new Random(20261202L);
    private long[] episodeStart;
    private int[] episodeCount;
    private double[] popularityCumulative;

    public DataSeeder(JdbcTemplate jdbc, DataSource dataSource,
                      @Value("${seed.webtoons:800}") int webtoonCount,
                      @Value("${seed.members:100000}") int memberCount,
                      @Value("${seed.accesses:300000}") int accessCount,
                      @Value("${seed.read-logs:2000000}") int readLogCount) {
        this.jdbc = jdbc;
        this.dataSource = dataSource;
        this.webtoonCount = webtoonCount;
        this.memberCount = memberCount;
        this.accessCount = accessCount;
        this.readLogCount = readLogCount;
    }

    /** 테이블을 새로 만들고, 장르부터 읽음 기록까지 순서대로 넣은 뒤 테이블별 행 수를 찍는다. */
    @Override
    public void run(String... args) {
        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
        long started = System.currentTimeMillis();

        new ResourceDatabasePopulator(new ClassPathResource("db/schema.sql")).execute(dataSource);
        insertGenres();
        insertWebtoons();
        insertPublishDays();
        insertEpisodes(now);
        insertImages();
        insertMembers(now);
        insertAccesses(now);
        insertReadLogs(now);

        log.info("가짜 데이터 생성 완료 ({}초)", (System.currentTimeMillis() - started) / 1000);
        for (String table : List.of("genre", "webtoon", "webtoon_publish_day", "episode", "episode_image",
                "member", "episode_access", "read_log")) {
            log.info("{}: {}행", table, jdbc.queryForObject("select count(*) from " + table, Long.class));
        }
        jdbc.queryForList("select day_of_week, count(*) cnt from webtoon_publish_day group by day_of_week")
                .forEach(row -> log.info("요일 {}: 작품 {}개", row.get("day_of_week"), row.get("cnt")));
        long hotFreeEpisode = episodeStart[1] + HOT_WEBTOON_EPISODES - 3;
        log.info("인기 작품 1번의 방금 무료로 바뀐 회차 episode_id={}", hotFreeEpisode);
    }

    /** 장르 10개. */
    private void insertGenres() {
        List<Object[]> rows = new ArrayList<>();
        for (int i = 0; i < GENRES.length; i++) {
            rows.add(new Object[]{i + 1, GENRES[i]});
        }
        jdbc.batchUpdate("insert into genre (genre_id, name) values (?, ?)", rows);
    }

    /**
     * 작품 800개. 관심 수는 번호가 작을수록 대체로 크게 만들어(1번이 약 180만) 인기가 몇 작품에 쏠리는 모양을 흉내 낸다.
     * 0~999를 무작위로 더하므로 관심 수가 비슷한 뒤쪽 번호에서는 이웃한 번호끼리 순서가 뒤집히기도 한다.
     * 이때 구한 관심 수 누적 합은 episode_access와 read_log를 만들 때 관심 수에 비례해 작품을 고르는 데 쓴다(pickPopularWebtoon).
     */
    private void insertWebtoons() {
        popularityCumulative = new double[webtoonCount + 1];
        List<Object[]> rows = new ArrayList<>();
        for (int id = 1; id <= webtoonCount; id++) {
            long favorite = Math.round(1_800_000 / Math.pow(id, 0.9)) + random.nextInt(1000);
            popularityCumulative[id] = popularityCumulative[id - 1] + favorite;
            long view = favorite * (5 + random.nextInt(16));
            double star = 9.0 + random.nextInt(100) / 100.0;
            int genreId = 1 + random.nextInt(GENRES.length);
            String rating = ageRating();
            if (id == 1) {
                // 인기 작품은 로그인 없이도 열리도록 15세로 둔다.
                // ageRating()은 그대로 불러서, 뒤에 뽑히는 난수가 달라지지 않게 한다.
                rating = "15";
            }
            rows.add(new Object[]{id, genreId, "작품 %03d".formatted(id),
                    "작가 %03d".formatted(id), "/thumbnails/webtoon/%d.jpg".formatted(id), rating,
                    "연재", star, view, favorite});
        }
        batch("insert into webtoon (webtoon_id, genre_id, title, author, thumbnail_url, age_rating, serial_status,"
                + " star_score, view_count, favorite_count) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", rows);
    }

    /** 이용 연령 비율: 전체 5/40, 12세 3/40, 15세 30/40, 18세 2/40. */
    private String ageRating() {
        int r = random.nextInt(40);
        if (r < 5) {
            return "ALL";
        }
        if (r < 8) {
            return "12";
        }
        if (r < 38) {
            return "15";
        }
        return "18";
    }

    /** 작품마다 연재 요일을 하나씩 돌아가며 정하고, 무작위 24개 작품에는 요일을 하나 더 준다. */
    private void insertPublishDays() {
        List<Object[]> rows = new ArrayList<>();
        for (int id = 1; id <= webtoonCount; id++) {
            rows.add(new Object[]{id, DAYS[(id - 1) % DAYS.length]});
        }
        Set<Integer> doubled = new HashSet<>();
        while (doubled.size() < 24) {
            doubled.add(1 + random.nextInt(webtoonCount));
        }
        for (int id : doubled) {
            rows.add(new Object[]{id, DAYS[id % DAYS.length]});
        }
        batch("insert into webtoon_publish_day (webtoon_id, day_of_week) values (?, ?)", rows);
    }

    /**
     * 작품마다 회차 20~653개. 회차 수가 적은 작품이 많도록 세제곱 분포로 뽑는다.
     * 1번 작품은 회차 653개이고 1분 전에 새 회차가 올라왔다. 나머지 작품은 1시간~7일 전에 마지막 회차가 올라왔다.
     */
    private void insertEpisodes(LocalDateTime now) {
        episodeStart = new long[webtoonCount + 1];
        episodeCount = new int[webtoonCount + 1];
        String sql = "insert into episode (episode_id, webtoon_id, volume_no, title, thumbnail_url, open_at,"
                + " free_open_at, star_score) values (?, ?, ?, ?, ?, ?, ?, ?)";
        List<Object[]> rows = new ArrayList<>();
        long nextId = 1;
        for (int webtoonId = 1; webtoonId <= webtoonCount; webtoonId++) {
            int count = webtoonId == 1
                    ? HOT_WEBTOON_EPISODES
                    : 20 + (int) (Math.pow(random.nextDouble(), 3) * 633);
            long offsetMinutes = webtoonId == 1 ? 1 : 60 + random.nextInt(7 * 24 * 60 - 60);
            LocalDateTime base = now.minusMinutes(offsetMinutes);
            episodeStart[webtoonId] = nextId;
            episodeCount[webtoonId] = count;
            for (int volume = 1; volume <= count; volume++) {
                // 마지막 회차의 공개 시각이 base다. 앞 회차는 7일씩 먼저 열렸고, 모든 회차는 공개 14일 뒤 무료로 바뀐다.
                LocalDateTime openAt = base.minusWeeks(count - volume);
                LocalDateTime freeOpenAt = openAt.plusDays(14);
                rows.add(new Object[]{nextId++, webtoonId, volume, volume + "화",
                        "/thumbnails/episode/%d/%d.jpg".formatted(webtoonId, volume),
                        Timestamp.valueOf(openAt), Timestamp.valueOf(freeOpenAt),
                        9.0 + random.nextInt(100) / 100.0});
                if (rows.size() >= BATCH) {
                    jdbc.batchUpdate(sql, rows);
                    rows.clear();
                }
            }
        }
        if (!rows.isEmpty()) {
            jdbc.batchUpdate(sql, rows);
        }
    }

    /** 작품마다 최근 5회차에만 컷 60~120장을 넣는다. 1번 작품의 최근 3회차는 110장이다. */
    private void insertImages() {
        String sql = "insert into episode_image (episode_id, seq, image_path, width, height) values (?, ?, ?, ?, ?)";
        List<Object[]> rows = new ArrayList<>();
        for (int webtoonId = 1; webtoonId <= webtoonCount; webtoonId++) {
            int count = episodeCount[webtoonId];
            for (int volume = Math.max(1, count - IMAGE_EPISODES_PER_WEBTOON + 1); volume <= count; volume++) {
                long episodeId = episodeStart[webtoonId] + volume - 1;
                int images = (webtoonId == 1 && volume >= count - 2) ? 110 : 60 + random.nextInt(61);
                for (int seq = 1; seq <= images; seq++) {
                    rows.add(new Object[]{episodeId, seq,
                            "/images/webtoon/%d/%d/%d.jpg".formatted(webtoonId, volume, seq),
                            690, 1600 + random.nextInt(800)});
                    if (rows.size() >= BATCH) {
                        jdbc.batchUpdate(sql, rows);
                        rows.clear();
                    }
                }
            }
        }
        if (!rows.isEmpty()) {
            jdbc.batchUpdate(sql, rows);
        }
    }

    /** 회원 10만 명. 70%는 지난 1,000일 안에 성인 인증을 했다. */
    private void insertMembers(LocalDateTime now) {
        List<Object[]> rows = new ArrayList<>();
        for (int id = 1; id <= memberCount; id++) {
            Timestamp adult = random.nextInt(10) < 7 ? Timestamp.valueOf(now.minusDays(random.nextInt(1000))) : null;
            rows.add(new Object[]{id, "독자" + id, adult});
        }
        batch("insert into member (member_id, nickname, adult_verified_at) values (?, ?, ?)", rows);
    }

    /**
     * 소장·대여 기록을 30만 번 뽑는다. 같은 (회원, 회차)가 다시 뽑히면 INSERT IGNORE로 건너뛰어 실제 행은 약 29만 8천 개다.
     * 인기 작품일수록 많고, 70%는 최신 두 회차(미리보기)다.
     * 20%는 대여이고 만료 시각이 seed 실행 시각부터 앞뒤 3일 안에 흩어져 있어서, 이미 끝난 대여도 섞인다.
     */
    private void insertAccesses(LocalDateTime now) {
        String sql = "insert ignore into episode_access (member_id, episode_id, access_type, expires_at)"
                + " values (?, ?, ?, ?)";
        List<Object[]> rows = new ArrayList<>();
        for (int i = 0; i < accessCount; i++) {
            int webtoonId = pickPopularWebtoon();
            int count = episodeCount[webtoonId];
            int volume = random.nextInt(10) < 7
                    ? count - random.nextInt(2)
                    : 1 + random.nextInt(count);
            boolean rent = random.nextInt(10) < 2;
            Timestamp expiresAt = rent ? Timestamp.valueOf(now.plusHours(random.nextInt(144) - 72)) : null;
            rows.add(new Object[]{1 + random.nextInt(memberCount), episodeStart[webtoonId] + volume - 1,
                    rent ? "RENT" : "OWN", expiresAt});
            if (rows.size() >= BATCH) {
                jdbc.batchUpdate(sql, rows);
                rows.clear();
            }
        }
        if (!rows.isEmpty()) {
            jdbc.batchUpdate(sql, rows);
        }
    }

    /**
     * 읽음 기록을 200만 번 뽑는다. 같은 (회원, 회차)가 다시 뽑히면 INSERT IGNORE로 건너뛰어 실제 행은 약 199만 5천 개다.
     * 인기 작품일수록, 최근 회차일수록 많고 읽은 시각은 seed 실행 시각부터 지난 60일 안이다.
     */
    private void insertReadLogs(LocalDateTime now) {
        String sql = "insert ignore into read_log (member_id, episode_id, read_at) values (?, ?, ?)";
        List<Object[]> rows = new ArrayList<>();
        for (int i = 0; i < readLogCount; i++) {
            int webtoonId = pickPopularWebtoon();
            int count = episodeCount[webtoonId];
            int volume = Math.max(1, count - (int) (Math.pow(random.nextDouble(), 2) * count));
            rows.add(new Object[]{1 + random.nextInt(memberCount), episodeStart[webtoonId] + volume - 1,
                    Timestamp.valueOf(now.minusMinutes(2 + random.nextInt(60 * 24 * 60)))});
            if (rows.size() >= BATCH) {
                jdbc.batchUpdate(sql, rows);
                rows.clear();
            }
        }
        if (!rows.isEmpty()) {
            jdbc.batchUpdate(sql, rows);
        }
    }

    /** 관심 수에 비례하는 확률로 작품 하나를 고른다. 관심 수 누적 합에서 이분 탐색한다. */
    private int pickPopularWebtoon() {
        double target = random.nextDouble() * popularityCumulative[webtoonCount];
        int index = Arrays.binarySearch(popularityCumulative, target);
        int found = index >= 0 ? index : -index - 1;
        return Math.max(1, Math.min(webtoonCount, found));
    }

    /** 행을 5,000개씩 나눠 batch insert한다. */
    private void batch(String sql, List<Object[]> rows) {
        for (int from = 0; from < rows.size(); from += BATCH) {
            jdbc.batchUpdate(sql, rows.subList(from, Math.min(rows.size(), from + BATCH)));
        }
    }
}
