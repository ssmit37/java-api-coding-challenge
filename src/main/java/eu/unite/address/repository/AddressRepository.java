package eu.unite.address.repository;

import eu.unite.address.model.Address;
import eu.unite.address.model.AddressType;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

/**
 * Data-access layer for addresses. All queries are parameterized to prevent SQL injection, and
 * filtering is pushed down to the database instead of being done in application memory.
 */
@Repository
public class AddressRepository {

  private static final RowMapper<Address> ROW_MAPPER =
      (rs, rowNum) ->
          new Address(
              rs.getString("id"),
              rs.getString("user_id"),
              rs.getString("address_name"),
              rs.getString("street"),
              rs.getString("city"),
              rs.getString("postal_code"),
              rs.getString("region"),
              rs.getString("country"),
              AddressType.valueOf(rs.getString("address_type")));

  private final JdbcTemplate jdbcTemplate;

  public AddressRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public List<Address> findAll() {
    return jdbcTemplate.query("SELECT * FROM addresses ORDER BY id", ROW_MAPPER);
  }

  public Optional<Address> findById(String id) {
    return jdbcTemplate
        .query("SELECT * FROM addresses WHERE id = ?", ROW_MAPPER, id)
        .stream()
        .findFirst();
  }

  public List<Address> findByUserId(String userId) {
    return jdbcTemplate.query(
        "SELECT * FROM addresses WHERE user_id = ? ORDER BY id", ROW_MAPPER, userId);
  }

  public List<Address> findByUserIdAndType(String userId, AddressType type) {
    return jdbcTemplate.query(
        "SELECT * FROM addresses WHERE user_id = ? AND address_type = ? ORDER BY id",
        ROW_MAPPER,
        userId,
        type.name());
  }

  public Address save(Address address) {
    jdbcTemplate.update(
        "INSERT INTO addresses "
            + "(id, user_id, address_name, street, city, postal_code, region, country, address_type) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
        address.id(),
        address.userId(),
        address.addressName(),
        address.street(),
        address.city(),
        address.postalCode(),
        address.region(),
        address.country(),
        address.type().name());
    return address;
  }
}
