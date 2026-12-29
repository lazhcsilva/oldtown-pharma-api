package br.com.oldtown.pharma.user.integration;

import br.com.oldtown.pharma.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserApiIntegrationTest {
    private static final String URL = "/api/v1/users";
    private static final String EMAIL = "signup@example.com";
    private static final String BODY = """
            {"firstName":"Test","lastName":"Customer","email":"signup@example.com","password":"Example123"}
            """;
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private PasswordEncoder encoder;
    @Autowired private ObjectMapper json;

    private long createCustomer() throws Exception {
        var result = mvc.perform(post(URL).contentType(APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist()).andReturn();
        return json.readTree(result.getResponse().getContentAsString()).path("id").asLong();
    }

    @Test
    void shouldExcludeOnlyTheOwnerWhenCheckingEmailUniqueness() throws Exception {
        long id = createCustomer();
        assertThat(users.existsByEmailAndIdNot(EMAIL, id)).isFalse();
        assertThat(users.existsByEmailAndIdNot(EMAIL, Long.MAX_VALUE)).isTrue();
    }

    @Test
    void shouldHashPasswordAndRejectDuplicateEmail() throws Exception {
        long id = createCustomer();
        var user = users.findById(id).orElseThrow();
        assertThat(encoder.matches("Example123", user.getPasswordHash())).isTrue();
        mvc.perform(post(URL).contentType(APPLICATION_JSON).content(BODY)).andExpect(status().isConflict());
        mvc.perform(get(URL + "/by-email").param("email", EMAIL))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        mvc.perform(get(URL + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL));
    }

    @Test
    void shouldKeepDeactivatedUserOnlyInUnfilteredAndInactiveLists() throws Exception {
        long id = createCustomer();
        mvc.perform(delete(URL + "/{id}", id)).andExpect(status().isNoContent());
        assertThat(users.findById(id).orElseThrow().isActive()).isFalse();
        for (String filter : new String[]{"", "?active=false"}) {
            mvc.perform(get(URL + filter).param("sort", "id,desc"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].email").value(EMAIL));
        }
        mvc.perform(get(URL).param("active", "true").param("sort", "id,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.email == 'signup@example.com')]").isEmpty());
    }

    @Test
    void shouldReturnNotFoundForUnknownCustomer() throws Exception {
        long id = Long.MAX_VALUE;
        mvc.perform(get(URL + "/{id}", id)).andExpect(status().isNotFound());
        mvc.perform(get(URL + "/by-email").param("email", EMAIL)).andExpect(status().isNotFound());
        mvc.perform(delete(URL + "/{id}", id)).andExpect(status().isNotFound());
        mvc.perform(patch(URL + "/{id}/password", id).contentType(APPLICATION_JSON).content("""
                {"oldPassword":"Example123","newPassword":"Example456","confirmNewPassword":"Example456"}
                """)).andExpect(status().isNotFound());
    }
}
