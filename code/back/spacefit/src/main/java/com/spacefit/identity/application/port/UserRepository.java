package com.spacefit.identity.application.port;

import com.spacefit.identity.application.model.PageRequest;
import com.spacefit.identity.application.model.PageResult;
import com.spacefit.identity.application.model.UserSearchCriteria;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.User;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository {

	Optional<User> findByEmail(NormalizedEmail email);

	Optional<User> findById(UUID userId);

	User save(User user);

	PageResult<User> search(UserSearchCriteria criteria, PageRequest pageRequest);

	boolean existsActiveOwner();

	boolean existsAnotherActiveOwner(UUID excludedUserId);
}
