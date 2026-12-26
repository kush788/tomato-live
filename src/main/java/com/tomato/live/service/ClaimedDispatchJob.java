
package com.tomato.live.service;

import java.util.UUID;

public record ClaimedDispatchJob(
        UUID jobId,
        UUID processingToken) {
}
