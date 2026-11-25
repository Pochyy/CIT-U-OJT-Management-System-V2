package com.citu.ojt.journal.api;

import jakarta.validation.constraints.Size;

public record JournalReviewRequest(@Size(max = 1000) String notes) {
}
