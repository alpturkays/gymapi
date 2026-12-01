package com.virtua.gym.invoice.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class InvoiceTest {

    private static final Long VALID_MEMBER_ID = 103L;
    private static final long VALID_AMOUNT = 900_99L;
    private static final LocalDate VALID_DUE_DATE = LocalDate.now().plusDays(15);

    @Test
    void shouldCreateDraftSuccessfully(){
        Invoice invoice = Invoice.createDraft(VALID_MEMBER_ID, VALID_AMOUNT, " usd ", VALID_DUE_DATE);

        assertNotNull(invoice);
        assertEquals(VALID_MEMBER_ID, invoice.getMemberId());
        assertEquals(VALID_AMOUNT, invoice.getAmount());
        assertEquals("USD", invoice.getCurrency());
        assertEquals(VALID_DUE_DATE, invoice.getDueDate());
        assertEquals(InvoiceStatus.DRAFT, invoice.getInvoiceStatus());
        assertNull(invoice.getPaidAt());

    }

    @Test
    void shouldThrowWhenMemberIdIsNull() {
        assertThrows(NullPointerException.class, () -> Invoice.createDraft(null, VALID_AMOUNT,
                "EUR", VALID_DUE_DATE));
    }
}