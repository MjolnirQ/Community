package ru.nsu.community.adapter.in.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.nsu.community.adapter.in.web.cursor.PostCursorCodec;
import ru.nsu.community.adapter.in.web.dto.FeedPage;
import ru.nsu.community.application.port.in.FeedManagementUseCase;
import ru.nsu.community.application.port.in.FeedPageResult;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/feed")
@RequiredArgsConstructor
public class FeedController {
    private final FeedManagementUseCase feedManagementUseCase;
    private final PostCursorCodec postCursorCodec;
    private final PostResponseMapper mapper;

    @GetMapping
    public FeedPage getFeed(
            @AuthenticationPrincipal UUID viewerId,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(name = "limit", defaultValue = "20") @Min(1) @Max(20) int limit,
            @RequestParam(name = "cursor", required = false) String cursor
    ) {
        String accessToken = viewerId == null ? null : authorization.substring(7);
        FeedPageResult page = feedManagementUseCase.getFeed(
                limit, postCursorCodec.decode(cursor), viewerId, accessToken
        );
        return mapper.toFeedPage(page);
    }
}
