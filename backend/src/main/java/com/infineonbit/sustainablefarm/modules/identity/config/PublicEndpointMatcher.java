package com.infineonbit.sustainablefarm.modules.identity.config;

import com.infineonbit.sustainablefarm.core.security.PublicEndpoint;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerExecutionChain;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.web.util.ServletRequestPathUtils;

/**
 * Matches the requests whose controller method is marked {@link PublicEndpoint}, so a module opens a
 * route without listing its path here (ADR 0005). The handler is looked up the way Spring MVC will
 * dispatch the request; a request no controller answers is not public.
 */
class PublicEndpointMatcher implements RequestMatcher {

    private final RequestMappingHandlerMapping handlerMappings;

    PublicEndpointMatcher(RequestMappingHandlerMapping handlerMappings) {
        this.handlerMappings = handlerMappings;
    }

    @Override
    public boolean matches(HttpServletRequest request) {
        // Outside the DispatcherServlet the parsed path is not cached yet: cache it for the lookup,
        // then put the request back as it was.
        Object previousPath = request.getAttribute(ServletRequestPathUtils.PATH_ATTRIBUTE);
        ServletRequestPathUtils.parseAndCache(request);
        try {
            HandlerExecutionChain chain = handlerMappings.getHandler(request);
            return chain != null && chain.getHandler() instanceof HandlerMethod method
                    && method.hasMethodAnnotation(PublicEndpoint.class);
        } catch (Exception e) {
            return false;
        } finally {
            if (previousPath == null) {
                request.removeAttribute(ServletRequestPathUtils.PATH_ATTRIBUTE);
            } else {
                request.setAttribute(ServletRequestPathUtils.PATH_ATTRIBUTE, previousPath);
            }
        }
    }
}
