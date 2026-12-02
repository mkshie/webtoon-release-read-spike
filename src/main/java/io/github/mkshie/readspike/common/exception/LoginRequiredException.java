package io.github.mkshie.readspike.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * 로그인이 필요한 요청에 X-Member-Id 헤더가 없을 때 401로 응답한다.
 * 18세 작품의 회차 목록·열람, 미리보기 회차 열람, 읽음 기록이 여기에 해당한다.
 * 18세 작품에서는 헤더의 회원이 member에 없을 때도 401이다.
 */
@ResponseStatus(HttpStatus.UNAUTHORIZED)
public class LoginRequiredException extends RuntimeException {

    public LoginRequiredException(String message) {
        super(message);
    }
}
