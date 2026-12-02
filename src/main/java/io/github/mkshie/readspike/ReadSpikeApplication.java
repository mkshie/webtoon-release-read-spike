package io.github.mkshie.readspike;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 웹툰 새 회차 공개 시간대의 작품·회차 조회 몰림을 재현하고 측정하는 실험 앱.
 * 실행 방법과 단계별 측정 결과는 README에 있다.
 * <p>
 * 주석의 "0단계 일반 버전"은 캐시, 회원별 표시 묶어 조회하기, 읽음 기록 모아 쓰기 같은 처리를 하나도 넣지 않은 기본 구현이다.
 * 개선 단계마다 이 구현과 같은 부하로 측정해 비교한다.
 * <p>
 * 주석의 쿼리 수는 SELECT·INSERT·UPDATE만 센 것이다.
 * 트랜잭션을 열고 닫는 문장(SET autocommit, COMMIT 등)은 요청마다 3~5개 더 나간다.
 */
@SpringBootApplication
public class ReadSpikeApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReadSpikeApplication.class, args);
    }
}
