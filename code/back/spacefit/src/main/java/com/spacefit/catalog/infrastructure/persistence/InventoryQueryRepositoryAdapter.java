package com.spacefit.catalog.infrastructure.persistence;

import com.spacefit.catalog.application.model.InventoryItemView;
import com.spacefit.catalog.application.model.InventorySearchCriteria;
import com.spacefit.catalog.application.model.InventorySort;
import com.spacefit.catalog.application.model.InventoryStatus;
import com.spacefit.catalog.application.model.InventorySummaryView;
import com.spacefit.catalog.application.model.PageRequest;
import com.spacefit.catalog.application.model.PageResult;
import com.spacefit.catalog.application.port.InventoryQueryRepository;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Repository
class InventoryQueryRepositoryAdapter implements InventoryQueryRepository {
	private static final String SELECT = """
			select s.id as stock_id, p.id as product_id, p.name as product_name,
			       c.id as category_id, c.name as category_name, p.active as product_active,
			       p.price as product_price, p.promotional_price,
			       v.id as variant_id, v.sku, v.color, v.size, v.barcode,
			       v.active as variant_active, v.price as variant_price,
			       (select i.url from catalog.product_image i where i.product_id = p.id
			        order by i.is_primary desc, i.position, i.id limit 1) as image_url,
			       s.quantity, s.reserved_quantity, s.quantity - s.reserved_quantity as available_quantity,
			       s.minimum_stock, s.updated_at,
			       (select max(m.created_at) from catalog.stock_movement m
			        where m.product_variant_id = v.id) as last_movement_at
			from catalog.stock s
			join catalog.product_variant v on v.id = s.product_variant_id
			join catalog.product p on p.id = v.product_id
			join catalog.category c on c.id = p.category_id
			""";

	private final NamedParameterJdbcTemplate jdbc;

	InventoryQueryRepositoryAdapter(NamedParameterJdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@Override
	@Transactional(readOnly = true)
	public PageResult<InventoryItemView> search(InventorySearchCriteria criteria, PageRequest request) {
		InventorySearchCriteria resolved = criteria == null
				? new InventorySearchCriteria(null, null, InventoryStatus.ALL, InventorySort.NAME_ASC) : criteria;
		MapSqlParameterSource parameters = new MapSqlParameterSource();
		String from = fromAndWhere(resolved, parameters);
		int fromIndex = from.indexOf("from catalog.stock");
		int whereIndex = from.indexOf(" where ", fromIndex);
		String prefix = from.substring(0, fromIndex);
		String filteredFrom = from.substring(fromIndex);
		long total = jdbc.queryForObject(prefix + "select count(*) " + filteredFrom, parameters, Long.class);
		parameters.addValue("limit", request.size()).addValue("offset", (long) request.page() * request.size());
		String sql = prefix + SELECT + from.substring(whereIndex) + orderBy(resolved.sort())
				+ " limit :limit offset :offset";
		List<InventoryItemView> content = jdbc.query(sql, parameters, this::map);
		return new PageResult<>(content, request.page(), request.size(), total);
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<InventoryItemView> findByVariantId(UUID variantId) {
		List<InventoryItemView> values = jdbc.query(SELECT + " where v.id = :variantId",
				new MapSqlParameterSource("variantId", variantId), this::map);
		return values.stream().findFirst();
	}

	@Override
	@Transactional(readOnly = true)
	public InventorySummaryView summary() {
		return jdbc.queryForObject("""
				select coalesce(sum(s.quantity), 0) physical,
				       coalesce(sum(s.reserved_quantity), 0) reserved,
				       count(*) variants,
				       count(*) filter (where p.active and v.active
				           and s.quantity - s.reserved_quantity > 0
				           and s.quantity - s.reserved_quantity <= s.minimum_stock) low_count,
				       count(*) filter (where p.active and v.active
				           and s.quantity - s.reserved_quantity = 0) out_count
				from catalog.stock s
				join catalog.product_variant v on v.id = s.product_variant_id
				join catalog.product p on p.id = v.product_id
				""", new MapSqlParameterSource(), (result, row) -> new InventorySummaryView(
				result.getLong("physical"), result.getLong("reserved"), result.getLong("variants"),
				result.getLong("low_count"), result.getLong("out_count")));
	}

	private String fromAndWhere(InventorySearchCriteria criteria, MapSqlParameterSource parameters) {
		StringBuilder sql = new StringBuilder();
		if (criteria.categoryId() != null) {
			sql.append("with recursive category_tree(id) as (select id from catalog.category where id = :categoryId union select c.id from catalog.category c join category_tree t on c.parent_id = t.id) ");
			parameters.addValue("categoryId", criteria.categoryId());
		}
		sql.append("from catalog.stock s join catalog.product_variant v on v.id=s.product_variant_id join catalog.product p on p.id=v.product_id join catalog.category c on c.id=p.category_id where 1=1");
		if (criteria.categoryId() != null) sql.append(" and p.category_id in (select id from category_tree)");
		if (criteria.query() != null && !criteria.query().isBlank()) {
			sql.append(" and lower(concat_ws(' ',p.name,v.sku,coalesce(v.barcode,''),v.color,v.size)) like :query");
			parameters.addValue("query", "%" + criteria.query().strip().toLowerCase(Locale.ROOT) + "%");
		}
		switch (criteria.status()) {
			case AVAILABLE -> sql.append(" and p.active and v.active and s.quantity-s.reserved_quantity>s.minimum_stock");
			case LOW -> sql.append(" and p.active and v.active and s.quantity-s.reserved_quantity>0 and s.quantity-s.reserved_quantity<=s.minimum_stock");
			case OUT -> sql.append(" and p.active and v.active and s.quantity-s.reserved_quantity=0");
			case INACTIVE -> sql.append(" and (not p.active or not v.active)");
			case ALL -> { }
		}
		return sql.toString();
	}

	private static String orderBy(InventorySort sort) {
		return switch (sort) {
			case QUANTITY_ASC -> " order by available_quantity asc, product_name asc, variant_id";
			case QUANTITY_DESC -> " order by available_quantity desc, product_name asc, variant_id";
			case UPDATED_DESC -> " order by updated_at desc, variant_id";
			case NAME_ASC -> " order by product_name asc, color asc, size asc, variant_id";
		};
	}

	private InventoryItemView map(ResultSet result, int row) throws SQLException {
		long available = result.getLong("available_quantity");
		long minimum = result.getLong("minimum_stock");
		return new InventoryItemView(result.getObject("stock_id", UUID.class),
				result.getObject("product_id", UUID.class), result.getString("product_name"),
				result.getObject("category_id", UUID.class), result.getString("category_name"),
				result.getBoolean("product_active"), result.getBigDecimal("product_price"),
				result.getBigDecimal("promotional_price"), result.getObject("variant_id", UUID.class),
				result.getString("sku"), result.getString("color"), result.getString("size"),
				result.getString("barcode"), result.getBoolean("variant_active"),
				result.getBigDecimal("variant_price"), result.getString("image_url"),
				result.getLong("quantity"), result.getLong("reserved_quantity"), available, minimum,
				available <= minimum, result.getTimestamp("updated_at").toInstant(),
				result.getTimestamp("last_movement_at") == null ? null
						: result.getTimestamp("last_movement_at").toInstant());
	}
}
