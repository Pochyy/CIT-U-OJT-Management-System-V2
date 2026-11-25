package com.citu.ojt.messaging.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StartConversationRequest(
        @NotNull Long recipientUserId,
        @Size(max = 4000) String message
) {
}
