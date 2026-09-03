package com.spacefit.catalog.api.common;

import com.spacefit.catalog.application.model.PageResult;

import java.util.List;
import java.util.function.Function;

public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

	public PageResponse {
		content = List.copyOf(content);
	}

	public static <S, T> PageResponse<T> from(PageResult<S> result, Function<S, T> mapper) {
		int pages = result.size() == 0 ? 0 : (int) Math.ceil((double) result.totalElements() / result.size());
		return new PageResponse<>(result.content().stream().map(mapper).toList(), result.page(), result.size(),
				result.totalElements(), pages);
	}
}
