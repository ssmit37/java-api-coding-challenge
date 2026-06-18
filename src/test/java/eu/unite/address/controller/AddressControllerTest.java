package eu.unite.address.controller;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AddressControllerTest {

  private static final String SEEDED_USER = "a1b2c3d4-e5f6-7890-abcd-ef1234567890";

  @Autowired private MockMvc mockMvc;

  @Test
  void returnsAllSeededAddresses() throws Exception {
    mockMvc
        .perform(get("/api/v1/addresses"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(16))));
  }

  @Test
  void returnsAddressesForUser() throws Exception {
    mockMvc
        .perform(get("/api/v1/users/{userId}/addresses", SEEDED_USER))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(3)));
  }

  @Test
  void filtersUserAddressesByType() throws Exception {
    mockMvc
        .perform(get("/api/v1/users/{userId}/addresses", SEEDED_USER).param("type", "INVOICE"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].type").value("INVOICE"));
  }

  @Test
  void returnsEmptyListForUnknownUser() throws Exception {
    mockMvc
        .perform(get("/api/v1/users/{userId}/addresses", "does-not-exist"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(0)));
  }

  @Test
  void rejectsInvalidTypeFilter() throws Exception {
    mockMvc
        .perform(get("/api/v1/users/{userId}/addresses", SEEDED_USER).param("type", "BOGUS"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void returnsNotFoundForUnknownAddressId() throws Exception {
    mockMvc.perform(get("/api/v1/addresses/{id}", "unknown-id")).andExpect(status().isNotFound());
  }

  @Test
  void createsAddressAndMakesItRetrievable() throws Exception {
    String payload =
        """
        {
          "userId": "11111111-2222-3333-4444-555555555555",
          "addressName": "new home",
          "street": "10 Test Street",
          "city": "Amsterdam",
          "postalCode": "1011AB",
          "region": "NH",
          "country": "NL",
          "type": "SHIPPING"
        }
        """;

    mockMvc
        .perform(post("/api/v1/addresses").contentType(MediaType.APPLICATION_JSON).content(payload))
        .andExpect(status().isCreated())
        .andExpect(header().exists("Location"))
        .andExpect(jsonPath("$.id").isNotEmpty())
        .andExpect(jsonPath("$.city").value("Amsterdam"));

    mockMvc
        .perform(
            get("/api/v1/users/{userId}/addresses", "11111111-2222-3333-4444-555555555555"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)));
  }

  @Test
  void rejectsInvalidCreatePayload() throws Exception {
    String payload =
        """
        {
          "userId": "",
          "addressName": "missing required fields"
        }
        """;

    mockMvc
        .perform(post("/api/v1/addresses").contentType(MediaType.APPLICATION_JSON).content(payload))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.fieldErrors").isNotEmpty());
  }
}
