package com.spacefit.storefrontcontent.application.command;

import java.time.Instant;

/** Transporta, de forma imutável, os dados de {@code PublicationCommand} entre a API e a aplicação. */
public record PublicationCommand(long expectedVersion, Instant publishedFrom, Instant publishedUntil) {}
