package com.spacefit.shared;

import java.util.Optional;

/** Safe view of the current authenticated technical actor. */
public interface CurrentActor {

	Optional<CurrentActorView> find();
}
