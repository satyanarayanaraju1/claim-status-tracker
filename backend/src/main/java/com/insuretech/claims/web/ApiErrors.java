package com.insuretech.claims.web;

import com.insuretech.claims.claim.ClaimExceptions.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import java.util.Map;

@RestControllerAdvice
class ApiErrors extends ResponseEntityExceptionHandler {
    private final ClaimQueries queries;

    ApiErrors(ClaimQueries queries) {
        this.queries = queries;
    }

    @ExceptionHandler(NotFound.class)
    ProblemDetail notFound(NotFound e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(UnknownAdjuster.class)
    ProblemDetail unknownAdjuster(UnknownAdjuster e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(RuleViolation.class)
    ProblemDetail rule(RuleViolation e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
    }

    @ExceptionHandler(StaleVersion.class)
    ProblemDetail stale(StaleVersion e) {
        return conflict(e.claimId());
    }

    /** Two requests passed the version check at once; the database let only one commit. */
    @ExceptionHandler(ConcurrencyFailureException.class)
    ProblemDetail lostRace(ConcurrencyFailureException e, HttpServletRequest request) {
        Map<?, ?> path = (Map<?, ?>) request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        return conflict((String) path.get("claimId"));
    }

    private ProblemDetail conflict(String claimId) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "The claim was changed by someone else");
        problem.setProperty("current", queries.detail(claimId));
        return problem;
    }
}
