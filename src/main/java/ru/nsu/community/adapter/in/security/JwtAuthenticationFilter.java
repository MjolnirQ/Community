package ru.nsu.community.adapter.in.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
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

        IntrospectionResponse introspectionResponse = userServiceClient.introspect(token);

        if (introspectionResponse.active()) {
            if (introspectionResponse.userId() == null) {
                throw new IllegalStateException(
                        "Active token response does not contain user_id"
                );
            }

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
