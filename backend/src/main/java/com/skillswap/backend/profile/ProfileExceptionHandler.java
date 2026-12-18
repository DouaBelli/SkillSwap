package com.skillswap.backend.profile;

import com.skillswap.backend.request.ApiException;
import com.skillswap.backend.request.dto.RequestDtos.ErrorBody;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Errors of the profile API become { "message": "..." } with the right HTTP status. */
@RestControllerAdvice(assignableTypes = ProfileController.class)
public class ProfileExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorBody> handleApi(ApiException e) {
        return ResponseEntity.status(e.getStatus()).body(new ErrorBody(e.getMessage()));
    }

    /** /api/users/abc/profile */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorBody> handleBadId(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.status(404).body(new ErrorBody("This user does not exist."));
    }
}
