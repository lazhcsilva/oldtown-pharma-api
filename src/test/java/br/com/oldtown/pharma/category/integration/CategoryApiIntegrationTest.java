package br.com.oldtown.pharma.category.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CategoryApiIntegrationTest {
    private static final String URL = "/api/v1/categories";
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;

    @Test
    void shouldCreateAndFindCategoryByIdNameAndPage() throws Exception {
        var body = mvc.perform(post(URL).contentType(APPLICATION_JSON)
                        .content("""
                                {"name":"Test category","description":"Test description"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.description").value("Test description"))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(body).path("id").asLong();
        mvc.perform(get(URL + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test category"));
        mvc.perform(get(URL + "/search").param("name", "Test category"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        mvc.perform(get(URL).param("sort", "id,desc").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(id));
    }

    @Test
    void shouldUpdateThenDeleteUnusedCategory() throws Exception {
        var result = mvc.perform(post(URL).contentType(APPLICATION_JSON).content("{\"name\":\"Before\"}"))
                .andExpect(status().isCreated()).andReturn();
        long id = json.readTree(result.getResponse().getContentAsString()).path("id").asLong();
        mvc.perform(put(URL + "/{id}", id).contentType(APPLICATION_JSON)
                        .content("{\"name\":\"After\",\"description\":\"Updated\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("After"))
                .andExpect(jsonPath("$.description").value("Updated"));
        mvc.perform(delete(URL + "/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get(URL + "/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectMalformedBody() throws Exception {
        mvc.perform(post(URL).contentType(APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed request body."));
    }
}
