package com.solecraft.review.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ReviewModerationRequest {

    @NotNull(message = "Approved flag is required")
    private Boolean approved;
}
