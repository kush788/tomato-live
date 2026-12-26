package com.tomato.live.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record EvalActorsRequest(

    @Min(0) @Max(500)
    int riders,

    @Min(0) @Max(500)
    int restaurants,

    @Min(0) @Max(500)
    int customers,

    @NotNull
    @Valid
    Near near,

    @Min(1) @Max(20)
    int rider_capacity

) {
    public record Near(
        @Min(-90) @Max(90)
        double lat,

        @Min(-180) @Max(180)
        double lng
    ) {
    }
}