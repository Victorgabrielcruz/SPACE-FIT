package com.spacefit.identity.infrastructure.persistence;

import com.spacefit.identity.application.model.PageRequest;
import com.spacefit.identity.application.model.PageResult;
import com.spacefit.identity.application.model.UserSearchCriteria;
import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.domain.authorization.RoleCode;
import com.spacefit.identity.domain.user.NormalizedEmail;
import com.spacefit.identity.domain.user.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.JoinType;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
final class UserRepositoryAdapter implements UserRepository {

	private final SpringDataUserRepository users;
	private final SpringDataRoleRepository roles;
	private final EntityManager entityManager;

	UserRepositoryAdapter(SpringDataUserRepository users, SpringDataRoleRepository roles, EntityManager entityManager) {
		this.users = users;
		this.roles = roles;
		this.entityManager = entityManager;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<User> findByEmail(NormalizedEmail email) {
		return users.findByEmail(email.value()).map(IdentityPersistenceMapper::toDomain);
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<User> findById(UUID userId) {
		return users.findWithAuthoritiesById(userId).map(IdentityPersistenceMapper::toDomain);
	}

	@Override
	@Transactional
	public User save(User user) {
		Set<RoleEntity> persistedRoles = new LinkedHashSet<>(roles.findAllByCodeIn(
				user.roles().stream().map(role -> role.code()).collect(Collectors.toSet())));
		if (persistedRoles.size() != user.roles().size()) {
			throw new IllegalStateException("Cannot persist a user with unknown roles");
		}
		UserEntity entity = users.findWithAuthoritiesById(user.id()).map(existing -> {
			if (existing.version() != user.version()) {
				throw new OptimisticLockingFailureException("User was concurrently modified: " + user.id());
			}
			existing.apply(user, persistedRoles);
			return existing;
		}).orElseGet(() -> new UserEntity(user, persistedRoles));
		return IdentityPersistenceMapper.toDomain(users.saveAndFlush(entity));
	}

	@Override
	@Transactional(readOnly = true)
	public PageResult<User> search(UserSearchCriteria criteria, PageRequest pageRequest) {
		Specification<UserEntity> specification = (root, query, builder) -> builder.conjunction();
		if (criteria.email() != null) {
			specification = specification.and((root, query, builder) ->
					builder.like(builder.lower(root.get("email")), "%" + criteria.email() + "%"));
		}
		if (criteria.active() != null) {
			specification = specification.and((root, query, builder) ->
					builder.equal(root.get("active"), criteria.active()));
		}
		if (criteria.role() != null) {
			specification = specification.and((root, query, builder) -> {
				query.distinct(true);
				return builder.equal(root.join("roles", JoinType.INNER).get("code"), criteria.role());
			});
		}
		org.springframework.data.domain.PageRequest springPage = org.springframework.data.domain.PageRequest.of(
				pageRequest.page(), pageRequest.size(), Sort.by(Sort.Direction.DESC, "createdAt"));
		Page<UserEntity> result = users.findAll(specification, springPage);
		return new PageResult<>(result.getContent().stream().map(IdentityPersistenceMapper::toDomain).toList(),
				result.getNumber(), result.getSize(), result.getTotalElements());
	}

	@Override
	@Transactional
	public boolean existsActiveOwner() {
		lockOwnerLifecycle();
		return !users.lockActiveUsersByRole(RoleCode.OWNER).isEmpty();
	}

	@Override
	@Transactional
	public boolean existsAnotherActiveOwner(UUID excludedUserId) {
		lockOwnerLifecycle();
		return !users.lockActiveUsersByRoleExcluding(RoleCode.OWNER, excludedUserId).isEmpty();
	}

	private void lockOwnerLifecycle() {
		entityManager.createNativeQuery(
				"select pg_advisory_xact_lock(hashtext('spacefit.identity.owner-lifecycle'))")
				.getSingleResult();
	}
}
