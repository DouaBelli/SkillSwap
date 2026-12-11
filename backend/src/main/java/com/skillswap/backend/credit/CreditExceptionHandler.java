package com.skillswap.backend.credit;

import com.skillswap.backend.request.ApiException;
import com.skillswap.backend.request.dto.RequestDtos.ErrorBody;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Errors of the credits API become { "message": "..." } with the right HTTP status. */
@RestControllerAdvice(assignableTypes = CreditController.class)
public class CreditExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorBody> handleApi(ApiException e) {
        return ResponseEntity.status(e.getStatus()).body(new ErrorBody(e.getMessage()));
    }
}
