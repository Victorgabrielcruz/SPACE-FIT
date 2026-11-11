package com.spacefit.order.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.UUID;

public record ReturnOperation(long sequence, Command command, UUID actorId, UUID correlationId,
                              Instant recordedAt, Revision resultRevision) {
    public enum Action {
        REVIEW, AUTHORIZE, RECEIVE, INSPECT, RESOLVE, REPORT_ARRIVAL;

        public String authority() { return "RETURN_" + name(); }
    }

    public enum PhysicalCondition { SELLABLE, NOT_SELLABLE, HOLD_FOR_EVALUATION }
    public enum Resolution { REFUND_DUE, HOLD_FOR_EVALUATION }
    public enum ArrivalLink { CONFIRMED, UNCERTAIN, UNMATCHED }

    public record Revision(@JsonProperty(required = true) long transitions,
                           @JsonProperty(required = true) long operations) {
        public Revision {
            if (transitions < 0 || operations < 0) throw new IllegalArgumentException("Invalid Return revision");
        }
    }

    public record Command(UUID id, UUID orderId, UUID returnId, UUID itemId, Action action,
                          Revision expectedRevision, UUID evidenceId, String result, ArrivalLink arrivalLink,
                          UUID prerequisiteId, String reason) {
        public Command {
            required(id);
            required(orderId);
            required(action);
            required(expectedRevision);
            required(evidenceId);
            boolean reasonRequired = action == Action.REVIEW || action == Action.REPORT_ARRIVAL
                    || (action == Action.INSPECT || action == Action.RESOLVE) && "HOLD_FOR_EVALUATION".equals(result);
            if (reasonRequired && reason == null) invalid();
            if (reason != null && (reason.isBlank() || reason.length() > 280 || !reason.equals(reason.strip())
                    || reason.codePoints().anyMatch(Character::isISOControl))) invalid();
            if (action != Action.REPORT_ARRIVAL) required(returnId);
            switch (action) {
                case REVIEW, AUTHORIZE -> {
                    if (itemId != null || result != null || arrivalLink != null || prerequisiteId != null) invalid();
                }
                case RECEIVE -> {
                    required(itemId);
                    if (result != null || arrivalLink != null || prerequisiteId != null) invalid();
                }
                case INSPECT -> {
                    required(itemId);
                    required(prerequisiteId);
                    PhysicalCondition.valueOf(required(result));
                    if (arrivalLink != null) invalid();
                }
                case RESOLVE -> {
                    required(itemId);
                    required(prerequisiteId);
                    Resolution.valueOf(required(result));
                    if (arrivalLink != null) invalid();
                }
                case REPORT_ARRIVAL -> {
                    required(arrivalLink);
                    if (result != null || prerequisiteId != null) invalid();
                    if (arrivalLink == ArrivalLink.CONFIRMED) {
                        required(returnId);
                        required(itemId);
                    } else if (itemId != null) invalid();
                }
            }
        }

        private static <T> T required(T value) {
            if (value == null) throw new IllegalArgumentException("Required Return command field is absent");
            return value;
        }

        private static void invalid() { throw new IllegalArgumentException("Invalid fields for Return action"); }
    }
}
