package ru.nsu.community.adapter.in.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import ru.nsu.community.adapter.in.web.RequestIdFilter;
import ru.nsu.community.adapter.in.web.dto.ApiErrorResponse;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@RequiredArgsConstructor
@Component
public class SecurityErrorWriter {
    private final ObjectMapper objectMapper;

    void write(HttpServletRequest request, HttpServletResponse response, HttpStatus status, String message) throws IOException {
        ApiErrorResponse error = ApiErrorResponse.of(status.name(), message, RequestIdFilter.getRequestId(request));
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getOutputStream().write(objectMapper.writeValueAsBytes(error));
    }
}
