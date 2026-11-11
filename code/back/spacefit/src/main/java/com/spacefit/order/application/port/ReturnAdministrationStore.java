package com.spacefit.order.application.port;

import com.spacefit.order.domain.ReturnOperation;
import com.spacefit.order.domain.ReturnOperation.*;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReturnAdministrationStore {
    void lockOrder(UUID orderId);
    Revision revision(UUID orderId);
    Optional<ReturnOperation> find(UUID commandId);
    Optional<ReturnOperation> latest(UUID returnId, UUID itemId, Action action);
    List<ReturnOperation> page(UUID orderId, long after);
    void receive(UUID returnId, UUID itemId);
    ReturnOperation append(Command command, UUID actorId, UUID correlationId);
}
