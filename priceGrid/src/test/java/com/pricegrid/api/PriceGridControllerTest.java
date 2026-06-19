package com.pricegrid.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "debug=false")
@AutoConfigureMockMvc
class PriceGridControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getPricesReturnsReferenceGrid() throws Exception {
        mockMvc.perform(get("/api/prices"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.widths", hasSize(15)))
                .andExpect(jsonPath("$.heights", hasSize(10)))
                .andExpect(jsonPath("$.widths[0]").value(24))
                .andExpect(jsonPath("$.widths[14]").value(174))
                .andExpect(jsonPath("$.prices[0].height").value(36))
                .andExpect(jsonPath("$.prices[0].values[0]").value(239))
                .andExpect(jsonPath("$.prices[9].values[14]").value(3526));
    }

    @Test
    @DirtiesContext
    void updatePriceChangesSelectedCell() throws Exception {
        mockMvc.perform(post("/api/prices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "height": 36,
                                  "width": 24,
                                  "price": 245
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prices[0].values[0]").value(245));
    }

    @Test
    void updatePriceRejectsUnknownCell() throws Exception {
        mockMvc.perform(post("/api/prices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "height": 999,
                                  "width": 24,
                                  "price": 245
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Price cell not found for height 999 and width 24"))
                .andExpect(jsonPath("$.path").value("/api/prices"));
    }

    @Test
    void updatePriceRejectsInvalidPayload() throws Exception {
        mockMvc.perform(post("/api/prices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "height": 36,
                                  "width": 24,
                                  "price": -1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("price must be zero or greater"))
                .andExpect(jsonPath("$.path").value("/api/prices"));
    }
}
