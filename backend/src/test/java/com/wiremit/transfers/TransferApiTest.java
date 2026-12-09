package com.wiremit.transfers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TransferApiTest extends IntegrationTest {

    // ---------- POST /transfers ----------

    @Test
    @DisplayName("creates a PENDING transfer with the fee and total calculated")
    void createsPendingTransferWithFeeAndTotal() throws Exception {
        postTransfer(body(1, 1, "66.67"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.amount").value(66.67))
                .andExpect(jsonPath("$.fee").value(2.00))
                .andExpect(jsonPath("$.total").value(68.67))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    @DisplayName("charges 3% once the amount is large enough")
    void chargesPercentageFee() throws Exception {
        postTransfer(body(1, 1, "1000.00"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fee").value(30.00))
                .andExpect(jsonPath("$.total").value(1030.00));
    }

    @ParameterizedTest(name = "amount {0} is accepted")
    @ValueSource(strings = {"10", "10.00", "1000", "1000.00"})
    void acceptsBoundaryAmounts(String amount) throws Exception {
        postTransfer(body(1, 1, amount)).andExpect(status().isCreated());
    }

    @ParameterizedTest(name = "amount {0} is rejected")
    @ValueSource(strings = {"0", "-20", "9.99", "1000.01", "10.999"})
    @DisplayName("rejects amounts outside 10 - 1000 or with more than 2 decimals")
    void rejectsInvalidAmounts(String amount) throws Exception {
        postTransfer(body(1, 1, amount))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details[0]", startsWith("amount:")));
    }

    @Test
    @DisplayName("rejects a request with missing fields, naming each one")
    void rejectsMissingFields() throws Exception {
        postTransfer("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details", hasSize(3)));
    }

    @Test
    @DisplayName("rejects a recipient that belongs to another customer")
    void rejectsRecipientOfAnotherCustomer() throws Exception {
        // Recipient 2 is real, but belongs to customer 2, not customer 1.
        postTransfer(body(1, 2, "50"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("does not belong")));
    }

    @Test
    @DisplayName("rejects an unknown customer")
    void rejectsUnknownCustomer() throws Exception {
        postTransfer(body(999, 1, "50"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Customer 999 does not exist"));
    }

    @Test
    @DisplayName("rejects a body that is not valid JSON")
    void rejectsMalformedJson() throws Exception {
        postTransfer("{ this is not json")
                .andExpect(status().isBadRequest());
    }

    // ---------- GET /transfers/{id} ----------

    @Test
    void returnsAnExistingTransfer() throws Exception {
        mockMvc.perform(get("/transfers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.amount").value(100.00))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void returns404ForUnknownTransfer() throws Exception {
        mockMvc.perform(get("/transfers/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Transfer 999 not found"));
    }

    // ---------- PATCH /transfers/{id}/cancel ----------

    @Test
    @DisplayName("cancels a PENDING transfer")
    void cancelsPendingTransfer() throws Exception {
        mockMvc.perform(patch("/transfers/1/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    @DisplayName("cancelling twice gives 409 the second time")
    void cancellingTwiceIsAConflict() throws Exception {
        mockMvc.perform(patch("/transfers/1/cancel")).andExpect(status().isOk());

        mockMvc.perform(patch("/transfers/1/cancel"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("CANCELLED")));
    }

    @Test
    @DisplayName("refuses to cancel a PAID transfer")
    void cannotCancelPaidTransfer() throws Exception {
        mockMvc.perform(patch("/transfers/2/cancel"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("PAID")));

        // ...and it really is still PAID.
        mockMvc.perform(get("/transfers/2"))
                .andExpect(jsonPath("$.status").value("PAID"));
    }

    @Test
    void cancelReturns404ForUnknownTransfer() throws Exception {
        mockMvc.perform(patch("/transfers/999/cancel"))
                .andExpect(status().isNotFound());
    }

    // ---------- GET /customers/{id}/transfers ----------

    @Test
    @DisplayName("lists a customer's transfers newest first")
    void listsTransfersNewestFirst() throws Exception {
        mockMvc.perform(get("/customers/1/transfers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].id").value(3))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[2].id").value(1));
    }

    @Test
    @DisplayName("filters the list by status")
    void filtersByStatus() throws Exception {
        mockMvc.perform(get("/customers/1/transfers").param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(3))
                .andExpect(jsonPath("$[1].id").value(1));
    }

    @Test
    void returns404ForUnknownCustomer() throws Exception {
        mockMvc.perform(get("/customers/999/transfers"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("rejects an unknown status filter and lists the allowed values")
    void rejectsUnknownStatusFilter() throws Exception {
        mockMvc.perform(get("/customers/1/transfers").param("status", "BOGUS"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Allowed values")));
    }

    // ---------- helpers ----------

    private ResultActions postTransfer(String json) throws Exception {
        return mockMvc.perform(post("/transfers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private static String body(long customerId, long recipientId, String amount) {
        return """
                {"customerId": %d, "recipientId": %d, "amount": %s}"""
                .formatted(customerId, recipientId, amount);
    }
}