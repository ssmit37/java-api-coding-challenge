package eu.unite.address.controller;

import eu.unite.address.dto.AddressResponse;
import eu.unite.address.dto.CreateAddressRequest;
import eu.unite.address.model.AddressType;
import eu.unite.address.service.AddressService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
public class AddressController {

  private final AddressService addressService;

  public AddressController(AddressService addressService) {
    this.addressService = addressService;
  }

  @GetMapping({"/api/v1/addresses", "/addresses"})
  public List<AddressResponse> getAllAddresses() {
    return addressService.getAllAddresses().stream().map(AddressResponse::from).toList();
  }

  @GetMapping({"/api/v1/addresses/{id}", "/addresses/{id}"})
  public AddressResponse getAddress(@PathVariable String id) {
    return AddressResponse.from(addressService.getAddress(id));
  }

  @GetMapping({"/api/v1/users/{userId}/addresses", "/{userId}/addresses"})
  public List<AddressResponse> getAddressesForUser(
      @PathVariable String userId, @RequestParam(required = false) AddressType type) {
    return addressService.getAddressesForUser(userId, type).stream()
        .map(AddressResponse::from)
        .toList();
  }

  @PostMapping({"/api/v1/addresses", "/addresses"})
  public ResponseEntity<AddressResponse> createAddress(
      @Valid @RequestBody CreateAddressRequest request, UriComponentsBuilder uriBuilder) {
    AddressResponse created = AddressResponse.from(addressService.createAddress(request));
    URI location =
        uriBuilder.path("/api/v1/addresses/{id}").buildAndExpand(created.id()).toUri();
    return ResponseEntity.created(location).body(created);
  }
}
