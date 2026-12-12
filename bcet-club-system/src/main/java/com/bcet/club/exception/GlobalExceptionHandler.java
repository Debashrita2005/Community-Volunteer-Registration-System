package com.bcet.club.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Global exception handler translating domain, security, validation, and runtime failures
 * into friendly styled error pages without leaking internal stack traces.
 */
@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler({UnauthorizedAccessException.class, AccessDeniedException.class})
    public ModelAndView handleForbidden(Exception ex) {
        ModelAndView mav = new ModelAndView("error/403", HttpStatus.FORBIDDEN);
        mav.addObject("errorMessage",
                ex.getMessage() != null ? ex.getMessage() : "You do not have permission to access this resource.");
        return mav;
    }

    @ExceptionHandler({ResourceNotFoundException.class, NoResourceFoundException.class})
    public ModelAndView handleNotFound(Exception ex, HttpServletRequest request) {
        ModelAndView mav = new ModelAndView("error/404", HttpStatus.NOT_FOUND);
        mav.addObject("errorMessage", ex.getMessage());
        mav.addObject("requestUri", request.getRequestURI());
        return mav;
    }

    @ExceptionHandler({BusinessException.class, DuplicateResourceException.class})
    public ModelAndView handleBusinessError(RuntimeException ex) {
        ModelAndView mav = new ModelAndView("error/error", HttpStatus.BAD_REQUEST);
        mav.addObject("statusCode", 400);
        mav.addObject("errorTitle", "Request Cannot Be Completed");
        mav.addObject("errorMessage", ex.getMessage());
        return mav;
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ModelAndView handleMaxUploadSize(MaxUploadSizeExceededException ex) {
        ModelAndView mav = new ModelAndView("error/error", HttpStatus.BAD_REQUEST);
        mav.addObject("statusCode", 400);
        mav.addObject("errorTitle", "File Too Large");
        mav.addObject("errorMessage", "Uploaded image exceeds the maximum allowed size of 2 MB.");
        return mav;
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception on request {}", request.getRequestURI(), ex);
        ModelAndView mav = new ModelAndView("error/500", HttpStatus.INTERNAL_SERVER_ERROR);
        mav.addObject("errorMessage", "An unexpected server error occurred. Please try again later.");
        return mav;
    }
}
