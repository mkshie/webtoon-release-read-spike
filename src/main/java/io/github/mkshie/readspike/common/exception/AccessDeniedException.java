package io.github.mkshie.readspike.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * X-Member-Id 헤더는 있지만 볼 권한이 없을 때 403으로 응답한다.
 * 성인 인증을 하지 않은 회원이 18세 작품을 열거나, 소장하지 않았고 대여 기간도 남지 않은 미리보기 회차를 열 때 쓴다.
 * 미리보기 회차에서는 그 회원이 member에 있는지 확인하지 않는다.
 */
@ResponseStatus(HttpStatus.FORBIDDEN)
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
