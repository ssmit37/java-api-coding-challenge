package eu.unite.address.service;

import eu.unite.address.dto.CreateAddressRequest;
import eu.unite.address.exception.AddressNotFoundException;
import eu.unite.address.model.Address;
import eu.unite.address.model.AddressType;
import eu.unite.address.repository.AddressRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Business logic for reading and creating addresses. */
@Service
public class AddressService {

  private final AddressRepository repository;

  public AddressService(AddressRepository repository) {
    this.repository = repository;
  }

  public List<Address> getAllAddresses() {
    return repository.findAll();
  }

  public Address getAddress(String id) {
    return repository.findById(id).orElseThrow(() -> new AddressNotFoundException(id));
  }

  /**
   * Returns the addresses belonging to a user, optionally filtered by type. Filtering happens in
   * the database rather than in memory.
   */
  public List<Address> getAddressesForUser(String userId, AddressType type) {
    return type == null
        ? repository.findByUserId(userId)
        : repository.findByUserIdAndType(userId, type);
  }

  public Address createAddress(CreateAddressRequest request) {
    Address address =
        new Address(
            UUID.randomUUID().toString(),
            request.userId(),
            request.addressName(),
            request.street(),
            request.city(),
            request.postalCode(),
            request.region(),
            request.country(),
            request.type());
    return repository.save(address);
  }
}
