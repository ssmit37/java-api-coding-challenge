package eu.unite.address.dto;

import eu.unite.address.model.Address;
import eu.unite.address.model.AddressType;

/**
 * API representation of an address returned to clients. Keeping this separate from the
 * {@link Address} domain model lets the persistence layer and the public contract evolve
 * independently.
 */
public record AddressResponse(
    String id,
    String userId,
    String addressName,
    String street,
    String city,
    String postalCode,
    String region,
    String country,
    AddressType type) {

  public static AddressResponse from(Address address) {
    return new AddressResponse(
        address.id(),
        address.userId(),
        address.addressName(),
        address.street(),
        address.city(),
        address.postalCode(),
        address.region(),
        address.country(),
        address.type());
  }
}
