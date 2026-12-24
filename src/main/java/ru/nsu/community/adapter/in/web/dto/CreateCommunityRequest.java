package ru.nsu.community.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import ru.nsu.community.application.port.in.CreateCommunityCommand;
import ru.nsu.community.domain.model.PostingPolicy;

import java.util.Locale;

public record CreateCommunityRequest(
        @NotBlank
        @Size(min = 3, max = 64)
        String name,

        @JsonProperty("posting_policy")
        @Pattern(regexp = "all_members|owner_only")
        String postingPolicy,
        @Size(max = 10000) String rules
) {
    public CreateCommunityRequest {
        if (name != null) {
            name = name.strip();
        }
    }

    public CreateCommunityCommand toCommand() {
        PostingPolicy policy = postingPolicy == null
                ? null
                : PostingPolicy.valueOf(postingPolicy.toUpperCase(Locale.ROOT));
        return new CreateCommunityCommand(name, policy, rules);
    }
}
