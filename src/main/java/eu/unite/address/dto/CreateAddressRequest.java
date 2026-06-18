package eu.unite.address.dto;

import eu.unite.address.model.AddressType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Payload accepted by the create-address endpoint.
 *
 * <p>The {@code id} is intentionally not part of the request: it is generated server-side to
 * guarantee uniqueness and prevent clients from overwriting existing records.
 */
public record CreateAddressRequest(
    @NotBlank @Size(max = 255) String userId,
    @NotBlank @Size(max = 255) String addressName,
    @NotBlank @Size(max = 255) String street,
    @NotBlank @Size(max = 255) String city,
    @NotBlank @Size(max = 255) String postalCode,
    @Size(max = 255) String region,
    @NotBlank @Size(max = 255) String country,
    @NotNull AddressType type) {}
