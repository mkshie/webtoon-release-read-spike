package io.github.mkshie.readspike.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * 작품이나 회차가 없거나, 아직 공개 시각이 오지 않은 회차를 열려고 할 때 404로 응답한다.
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
