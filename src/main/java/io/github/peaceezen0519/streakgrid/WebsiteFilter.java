package io.github.peaceezen0519.streakgrid;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Keeps other websites out.
 *
 * <p>A website can make its own name lead to this computer. To the browser, Streakgrid would then be
 * a part of that website, which could read and change everything. So only known names are answered.
 *
 * <p>A website could also show Streakgrid inside its own page, hidden below something that people
 * like to click. The headers forbid that. Browsers that know the second one ignore the first.
 */
@Component
class WebsiteFilter extends OncePerRequestFilter {
    private final Set<String> hosts;

    WebsiteFilter(@Value("${streakgrid.hosts}") Set<String> hosts) {
        this.hosts = hosts;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Content-Security-Policy", "frame-ancestors 'none'");
        if (!hosts.contains(request.getServerName().toLowerCase(Locale.ROOT))) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("text/plain;charset=UTF-8");
            response.getWriter().println("Streakgrid does not answer to this name. See README.md");
            return;
        }
        chain.doFilter(request, response);
    }
}
