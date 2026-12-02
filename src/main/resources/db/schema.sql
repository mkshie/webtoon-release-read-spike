-- 0단계 일반 버전 스키마
-- 기본 키와 외래 키(InnoDB가 외래 키 컬럼에 자동으로 만드는 인덱스)만 둔다.
-- 요약 컬럼(last_volume_no, last_opened_at), 공개 처리 표시(open_processed_at), 추가 인덱스는 넣지 않는다.

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS read_log;
DROP TABLE IF EXISTS episode_access;
DROP TABLE IF EXISTS episode_image;
DROP TABLE IF EXISTS episode;
DROP TABLE IF EXISTS webtoon_publish_day;
DROP TABLE IF EXISTS webtoon;
DROP TABLE IF EXISTS genre;
DROP TABLE IF EXISTS member;
SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE genre (
    genre_id INT          NOT NULL AUTO_INCREMENT,
    name     VARCHAR(30)  NOT NULL,
    PRIMARY KEY (genre_id)
);

CREATE TABLE webtoon (
    webtoon_id     BIGINT       NOT NULL AUTO_INCREMENT,
    genre_id       INT          NOT NULL,
    title          VARCHAR(100) NOT NULL,
    author         VARCHAR(100) NOT NULL,
    thumbnail_url  VARCHAR(255) NOT NULL,
    age_rating     VARCHAR(10)  NOT NULL,
    serial_status  VARCHAR(10)  NOT NULL,
    star_score     DECIMAL(4, 2) NOT NULL,
    view_count     BIGINT       NOT NULL,
    favorite_count BIGINT       NOT NULL,
    PRIMARY KEY (webtoon_id),
    CONSTRAINT fk_webtoon_genre FOREIGN KEY (genre_id) REFERENCES genre (genre_id)
);

CREATE TABLE webtoon_publish_day (
    webtoon_id  BIGINT      NOT NULL,
    day_of_week VARCHAR(10) NOT NULL,
    PRIMARY KEY (webtoon_id, day_of_week),
    CONSTRAINT fk_publish_day_webtoon FOREIGN KEY (webtoon_id) REFERENCES webtoon (webtoon_id)
);

CREATE TABLE episode (
    episode_id    BIGINT       NOT NULL AUTO_INCREMENT,
    webtoon_id    BIGINT       NOT NULL,
    volume_no     INT          NOT NULL,
    title         VARCHAR(100) NOT NULL,
    thumbnail_url VARCHAR(255) NOT NULL,
    open_at       DATETIME     NOT NULL,
    free_open_at  DATETIME     NOT NULL,
    star_score    DECIMAL(4, 2) NOT NULL,
    PRIMARY KEY (episode_id),
    CONSTRAINT fk_episode_webtoon FOREIGN KEY (webtoon_id) REFERENCES webtoon (webtoon_id)
);

CREATE TABLE episode_image (
    image_id   BIGINT       NOT NULL AUTO_INCREMENT,
    episode_id BIGINT       NOT NULL,
    seq        INT          NOT NULL,
    image_path VARCHAR(255) NOT NULL,
    width      INT          NOT NULL,
    height     INT          NOT NULL,
    PRIMARY KEY (image_id),
    CONSTRAINT fk_image_episode FOREIGN KEY (episode_id) REFERENCES episode (episode_id)
);

CREATE TABLE member (
    member_id         BIGINT      NOT NULL AUTO_INCREMENT,
    nickname          VARCHAR(50) NOT NULL,
    adult_verified_at DATETIME    NULL,
    PRIMARY KEY (member_id)
);

CREATE TABLE episode_access (
    member_id   BIGINT      NOT NULL,
    episode_id  BIGINT      NOT NULL,
    access_type VARCHAR(10) NOT NULL,
    expires_at  DATETIME    NULL,
    PRIMARY KEY (member_id, episode_id),
    CONSTRAINT fk_access_member FOREIGN KEY (member_id) REFERENCES member (member_id),
    CONSTRAINT fk_access_episode FOREIGN KEY (episode_id) REFERENCES episode (episode_id)
);

CREATE TABLE read_log (
    member_id  BIGINT   NOT NULL,
    episode_id BIGINT   NOT NULL,
    read_at    DATETIME NOT NULL,
    PRIMARY KEY (member_id, episode_id),
    CONSTRAINT fk_read_member FOREIGN KEY (member_id) REFERENCES member (member_id),
    CONSTRAINT fk_read_episode FOREIGN KEY (episode_id) REFERENCES episode (episode_id)
);
