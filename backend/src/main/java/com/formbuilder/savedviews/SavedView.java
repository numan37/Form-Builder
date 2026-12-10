package com.formbuilder.savedviews;

import com.formbuilder.records.FilterDsl;

import java.time.Instant;
import java.util.UUID;

public record SavedView(UUID id, String userId, String name, FilterDsl filterDsl, Instant createdAt) {}
