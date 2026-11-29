package com.neurosync.kinemo.iam.interfaces.rest;
import com.neurosync.kinemo.child.interfaces.rest.CareInvitationsController;
import com.neurosync.kinemo.clinicalguidanceroutine.interfaces.rest.ChildProfessionalsController;
import org.springframework.web.bind.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.core.Ordered;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
@RestControllerAdvice(assignableTypes = {UsersController.class, TokensController.class, CareInvitationsController.class, ChildProfessionalsController.class}) @Order(Ordered.HIGHEST_PRECEDENCE)
public class IamExceptionHandler {
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ProblemDetail> status(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(ProblemDetail.forStatusAndDetail(e.getStatusCode(), e.getReason() == null ? "Solicitud no permitida." : e.getReason()));
    }
    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    ResponseEntity<ProblemDetail> invalid(Exception e) {
        return ResponseEntity.badRequest().body(ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Revisa los datos de la solicitud."));
    }
}
