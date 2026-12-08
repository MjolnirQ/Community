package ru.nsu.community.adapter.in.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.client.RestClientException;
import org.springframework.web.filter.OncePerRequestFilter;
import ru.nsu.community.adapter.out.user.UserServiceClient;
import ru.nsu.community.adapter.out.user.dto.IntrospectionResponse;

import java.io.IOException;
import java.util.Collections;

@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final UserServiceClient userServiceClient;
    private final SecurityErrorWriter errorWriter;


    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    )
            throws ServletException, IOException {
        String authorizationHeader = request.getHeader("Authorization");

        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authorizationHeader.substring(7);

        IntrospectionResponse introspectionResponse;
        try {
            introspectionResponse = userServiceClient.introspect(token);
        } catch (RestClientException exception) {
            errorWriter.write(request, response, HttpStatus.SERVICE_UNAVAILABLE,
                    "Session verification service is unavailable");
            return;
        }

        if (introspectionResponse == null
                || (introspectionResponse.active() && introspectionResponse.userId() == null)) {
            errorWriter.write(request, response, HttpStatus.SERVICE_UNAVAILABLE,
                    "Session verification service returned an invalid response");
            return;
        }

        if (introspectionResponse.active()) {
            Authentication authentication = new UsernamePasswordAuthenticationToken(
                    introspectionResponse.userId(),
                    null,
                    Collections.emptyList()
            );

            SecurityContextHolder.getContext().setAuthentication(authentication);

            filterChain.doFilter(request, response);
        } else {
            errorWriter.write(request, response, HttpStatus.UNAUTHORIZED, "Invalid access token");
        }
    }
}
