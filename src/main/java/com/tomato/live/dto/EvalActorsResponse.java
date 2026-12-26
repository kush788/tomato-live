package com.tomato.live.dto;

import java.util.List;
import java.util.UUID;

public record EvalActorsResponse(
    List<Actor> customers,
    List<Actor> restaurants,
    List<RiderActor> riders
) {
    public record Actor(
        UUID id,
        String token
    ) {
    }

    public record RiderActor(
        UUID id,
        String token,
        int capacity
    ) {
    }
}