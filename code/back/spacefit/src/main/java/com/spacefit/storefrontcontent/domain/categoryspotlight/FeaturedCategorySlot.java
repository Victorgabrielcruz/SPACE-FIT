package com.spacefit.storefrontcontent.domain.categoryspotlight;

import com.spacefit.storefrontcontent.domain.DomainValidationException;

import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class FeaturedCategorySlot {

	private final UUID id;
	private final UUID homePageId;
	private final UUID categoryId;
	private int position;
	private final Instant createdAt;
	private Instant updatedAt;

	private FeaturedCategorySlot(UUID id, UUID homePageId, UUID categoryId, int position,
			Instant createdAt, Instant updatedAt) {
		this.id = Objects.requireNonNull(id, "Featured category slot id is required");
		this.homePageId = Objects.requireNonNull(homePageId, "Featured category home page id is required");
		this.categoryId = Objects.requireNonNull(categoryId, "Featured category id is required");
		this.position = requirePosition(position);
		this.createdAt = Objects.requireNonNull(createdAt, "Featured category creation timestamp is required");
		this.updatedAt = Objects.requireNonNull(updatedAt, "Featured category update timestamp is required");
		if (updatedAt.isBefore(createdAt)) {
			throw new DomainValidationException("Featured category update timestamp cannot precede creation");
		}
	}

	public static FeaturedCategorySlot create(UUID id, UUID homePageId, UUID categoryId,
			int position, Instant now) {
		return new FeaturedCategorySlot(id, homePageId, categoryId, position, now, now);
	}

	public static FeaturedCategorySlot restore(UUID id, UUID homePageId, UUID categoryId,
			int position, Instant createdAt, Instant updatedAt) {
		return new FeaturedCategorySlot(id, homePageId, categoryId, position, createdAt, updatedAt);
	}

	public void reorder(int position, Instant now) {
		int candidate = requirePosition(position);
		if (candidate != this.position) {
			requireMutationTime(now);
			this.position = candidate;
			this.updatedAt = now;
		}
	}

	public static void validateSelection(UUID homePageId, Collection<FeaturedCategorySlot> slots) {
		Objects.requireNonNull(homePageId, "Featured category home page id is required");
		if (slots == null) {
			throw new DomainValidationException("Featured category slots are required");
		}
		Set<UUID> ids = new HashSet<>();
		Set<UUID> categoryIds = new HashSet<>();
		Set<Integer> positions = new HashSet<>();
		for (FeaturedCategorySlot slot : slots) {
			if (slot == null) {
				throw new DomainValidationException("Featured category slots cannot contain null");
			}
			if (!homePageId.equals(slot.homePageId)) {
				throw new DomainValidationException("Featured category belongs to another home page");
			}
			if (!ids.add(slot.id)) {
				throw new DomainValidationException("Featured category slot ids must be unique");
			}
			if (!categoryIds.add(slot.categoryId)) {
				throw new DuplicateFeaturedCategoryException();
			}
			if (!positions.add(slot.position)) {
				throw new DomainValidationException("Featured category positions must be unique");
			}
		}
		for (int position = 0; position < slots.size(); position++) {
			if (!positions.contains(position)) {
				throw new DomainValidationException("Featured category positions must be contiguous from zero");
			}
		}
	}

	public static void reorderAll(Collection<FeaturedCategorySlot> slots, List<UUID> orderedSlotIds,
			Instant now) {
		if (slots == null || orderedSlotIds == null || slots.size() != orderedSlotIds.size()
				|| orderedSlotIds.stream().anyMatch(Objects::isNull)
				|| new HashSet<>(orderedSlotIds).size() != slots.size()) {
			throw new DomainValidationException("Featured category order must contain every slot exactly once");
		}
		Set<UUID> currentIds = slots.stream().map(FeaturedCategorySlot::id)
				.collect(java.util.stream.Collectors.toUnmodifiableSet());
		if (!currentIds.equals(new HashSet<>(orderedSlotIds))) {
			throw new DomainValidationException("Featured category order contains an unknown slot");
		}
		for (FeaturedCategorySlot slot : slots) {
			slot.requireMutationTime(now);
		}
		for (int index = 0; index < orderedSlotIds.size(); index++) {
			UUID slotId = orderedSlotIds.get(index);
			FeaturedCategorySlot slot = slots.stream().filter(candidate -> candidate.id.equals(slotId))
					.findFirst().orElseThrow();
			slot.reorder(index, now);
		}
	}

	private static int requirePosition(int position) {
		if (position < 0) {
			throw new DomainValidationException("Featured category position cannot be negative");
		}
		return position;
	}

	private void requireMutationTime(Instant now) {
		Objects.requireNonNull(now, "Current timestamp is required");
		if (now.isBefore(updatedAt)) {
			throw new DomainValidationException("Featured category update timestamp cannot move backwards");
		}
	}

	public UUID id() { return id; }
	public UUID homePageId() { return homePageId; }
	public UUID categoryId() { return categoryId; }
	public int position() { return position; }
	public Instant createdAt() { return createdAt; }
	public Instant updatedAt() { return updatedAt; }
}
