package com.xg0m.finledger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class FinLedgerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void supportsIdempotentDoubleEntryTransfersAndRejectsOverdraft() throws Exception {
        String aliceBody = mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ownerName":"Alice","currency":"PLN","initialBalance":1000.00}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String bobBody = mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ownerName":"Bob","currency":"PLN","initialBalance":250.00}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String aliceId = objectMapper.readTree(aliceBody).get("id").asText();
        String bobId = objectMapper.readTree(bobBody).get("id").asText();

        String transferPayload = """
                {"idempotencyKey":"tx-001","fromAccountId":"%s","toAccountId":"%s","amount":300.00}
                """.formatted(aliceId, bobId);

        String firstTx = mockMvc.perform(post("/api/v1/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferPayload))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // Retry with same idempotencyKey must replay original transfer without double debit
        String replayTx = mockMvc.perform(post("/api/v1/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferPayload))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode tx1 = objectMapper.readTree(firstTx);
        JsonNode tx2 = objectMapper.readTree(replayTx);
        assertThat(tx1.get("id").asText()).isEqualTo(tx2.get("id").asText());

        mockMvc.perform(get("/api/v1/accounts/" + aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(700.00));

        mockMvc.perform(get("/api/v1/accounts/" + bobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(550.00));

        // Overdraft must be rejected with 409 Conflict
        String overdraftPayload = """
                {"idempotencyKey":"tx-002","fromAccountId":"%s","toAccountId":"%s","amount":9999.00}
                """.formatted(aliceId, bobId);

        mockMvc.perform(post("/api/v1/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(overdraftPayload))
                .andExpect(status().isConflict());
    }
}
