package com.bcet.club.controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Handles servlet-level error dispatches and Spring Security accessDeniedPage redirects.
 */
@Controller
public class CustomErrorController implements ErrorController {

    @GetMapping("/error/403")
    public String accessDenied() {
        return "error/403";
    }

    @GetMapping("/error/404")
    public String notFound() {
        return "error/404";
    }

    @GetMapping("/error/500")
    public String serverError() {
        return "error/500";
    }

    @RequestMapping("/error")
    public String handleError(HttpServletRequest request, Model model) {
        Object status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        if (status != null) {
            int code = Integer.parseInt(status.toString());
            if (code == 403) {
                return "error/403";
            }
            if (code == 404) {
                return "error/404";
            }
            if (code >= 500) {
                return "error/500";
            }
            model.addAttribute("statusCode", code);
        } else {
            model.addAttribute("statusCode", 500);
        }
        model.addAttribute("errorTitle", "Something Went Wrong");
        model.addAttribute("errorMessage", "We could not complete your request.");
        return "error/error";
    }
}
