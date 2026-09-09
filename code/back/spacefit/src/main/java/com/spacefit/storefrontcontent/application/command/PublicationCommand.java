package com.spacefit.storefrontcontent.application.command;

import java.time.Instant;

public record PublicationCommand(long expectedVersion, Instant publishedFrom, Instant publishedUntil) {}
