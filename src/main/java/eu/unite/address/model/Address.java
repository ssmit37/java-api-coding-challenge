package eu.unite.address.model;

/**
 * Immutable domain representation of an address as stored in the database.
 */
public record Address(
    String id,
    String userId,
    String addressName,
    String street,
    String city,
    String postalCode,
    String region,
    String country,
    AddressType type) {}
