package com.spacefit.favorites.infrastructure;

import com.spacefit.favorites.application.port.FavoriteRepository;
import com.spacefit.favorites.domain.Favorite;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Persistência JDBC enxuta; o schema não possui FKs entre módulos. */
@Repository
class JdbcFavoriteRepository implements FavoriteRepository {
	private final JdbcTemplate jdbc;

	JdbcFavoriteRepository(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	public Optional<Favorite> find(UUID customerId, UUID productId) {
		return jdbc.query("select id, customer_id, product_id, created_at from favorites.favorite "
				+ "where customer_id = ? and product_id = ?", this::map, customerId, productId)
				.stream().findFirst();
	}

	@Override
	public Favorite save(Favorite favorite) {
		jdbc.update("insert into favorites.favorite (id, customer_id, product_id, created_at) "
				+ "values (?, ?, ?, ?) on conflict (customer_id, product_id) do nothing",
				favorite.id(), favorite.customerId(), favorite.productId(), favorite.createdAt());
		return find(favorite.customerId(), favorite.productId()).orElseThrow();
	}

	@Override
	public void delete(UUID customerId, UUID productId) {
		jdbc.update("delete from favorites.favorite where customer_id = ? and product_id = ?",
				customerId, productId);
	}

	@Override
	public List<Favorite> list(UUID customerId, int page, int size) {
		return jdbc.query("select id, customer_id, product_id, created_at from favorites.favorite "
				+ "where customer_id = ? order by created_at desc, id asc limit ? offset ?",
				this::map, customerId, size, Math.multiplyExact(page, size));
	}

	@Override
	public long count(UUID customerId) {
		Long count = jdbc.queryForObject("select count(*) from favorites.favorite where customer_id = ?",
				Long.class, customerId);
		return count == null ? 0 : count;
	}

	@Override
	public List<UUID> findProductIds(UUID customerId, Collection<UUID> productIds) {
		String placeholders = String.join(",", java.util.Collections.nCopies(productIds.size(), "?"));
		Object[] arguments = new Object[productIds.size() + 1];
		arguments[0] = customerId;
		int index = 1;
		for (UUID productId : productIds) arguments[index++] = productId;
		return jdbc.query("select product_id from favorites.favorite where customer_id = ? "
				+ "and product_id in (" + placeholders + ") order by created_at desc",
				(rs, row) -> rs.getObject("product_id", UUID.class), arguments);
	}

	private Favorite map(ResultSet rs, int row) throws SQLException {
		return new Favorite(rs.getObject("id", UUID.class), rs.getObject("customer_id", UUID.class),
				rs.getObject("product_id", UUID.class), rs.getTimestamp("created_at").toInstant());
	}
}
