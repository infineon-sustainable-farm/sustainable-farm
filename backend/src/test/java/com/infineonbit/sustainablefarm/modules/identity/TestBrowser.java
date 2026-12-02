package com.infineonbit.sustainablefarm.modules.identity;

import jakarta.servlet.http.Cookie;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Calls the API as the frontend does: it keeps the cookies (SF_SESSION, XSRF-TOKEN) and sends the
 * CSRF token back in the X-XSRF-TOKEN header on every write.
 */
final class TestBrowser {

    private final MockMvc mockMvc;
    private final Map<String, Cookie> cookies = new LinkedHashMap<>();

    TestBrowser(MockMvc mockMvc) throws Exception {
        this.mockMvc = mockMvc;
        send(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/auth/status"));
    }

    ResultActions get(String path) throws Exception {
        return send(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(path));
    }

    ResultActions write(HttpMethod method, String path, String json) throws Exception {
        MockHttpServletRequestBuilder builder = request(method, path).contentType(MediaType.APPLICATION_JSON);
        if (json != null) {
            builder.content(json);
        }
        Cookie xsrf = cookies.get("XSRF-TOKEN");
        if (xsrf != null) {
            builder.header("X-XSRF-TOKEN", xsrf.getValue());
        }
        return send(builder);
    }

    ResultActions post(String path, String json) throws Exception {
        return write(HttpMethod.POST, path, json);
    }

    /** A write without the CSRF header, as another site would send it. */
    ResultActions postWithoutCsrf(String path, String json) throws Exception {
        return send(request(HttpMethod.POST, path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    ResultActions signIn(String email, String password) throws Exception {
        return post("/api/auth/login", "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
    }

    private ResultActions send(MockHttpServletRequestBuilder builder) throws Exception {
        if (!cookies.isEmpty()) {
            builder.cookie(cookies.values().toArray(Cookie[]::new));
        }
        ResultActions result = mockMvc.perform(builder);
        for (Cookie cookie : result.andReturn().getResponse().getCookies()) {
            if (cookie.getMaxAge() == 0) {
                cookies.remove(cookie.getName());
            } else {
                cookies.put(cookie.getName(), cookie);
            }
        }
        return result;
    }
}
