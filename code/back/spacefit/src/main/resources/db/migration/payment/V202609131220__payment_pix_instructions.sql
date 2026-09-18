CREATE TABLE payment.pix_instruction (
    attempt_id UUID NOT NULL,
    copy_and_paste TEXT,
    qr_code_base64 TEXT,
    ticket_url TEXT,
    expires_at TIMESTAMPTZ,
    CONSTRAINT pk_payment_pix_instruction PRIMARY KEY (attempt_id),
    CONSTRAINT fk_payment_pix_instruction_attempt
        FOREIGN KEY (attempt_id) REFERENCES payment.payment_attempt (id) ON DELETE CASCADE,
    CONSTRAINT ck_payment_pix_instruction_display CHECK (
        copy_and_paste IS NOT NULL OR qr_code_base64 IS NOT NULL OR ticket_url IS NOT NULL
    ),
    CONSTRAINT ck_payment_pix_instruction_lengths CHECK (
        (copy_and_paste IS NULL OR length(copy_and_paste) BETWEEN 1 AND 4096)
        AND (qr_code_base64 IS NULL OR length(qr_code_base64) BETWEEN 1 AND 131072)
        AND (ticket_url IS NULL OR length(ticket_url) BETWEEN 1 AND 2048)
    )
);

COMMENT ON TABLE payment.pix_instruction IS
    'Allowlisted Pix display instructions only; never persist a full provider payload';
