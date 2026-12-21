package com.insurance.application.util;

import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.util.UriComponentsBuilder;

import jakarta.servlet.http.HttpServletRequest;

/** Thymeleaf helper (@pageLinks) that rebuilds the current URL with a different page number, keeping the filters. */
@Component("pageLinks")
public class PageLinks {

    public String url(int page) {
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath(request.getRequestURI());
        request.getParameterMap().forEach((name, values) -> {
            if (!"page".equals(name)) {
                builder.queryParam(name, (Object[]) values);
            }
        });
        return builder.queryParam("page", page).build().encode().toUriString();
    }
}
