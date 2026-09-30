package com.spacefit.order;

/** Owner-authorized homologation notice. Change the version whenever the text changes. */
public final class DeliveryPolicy {
    public static final String ID = "external-store-delivery";
    public static final String VERSION = "homologation-2026-09-30-v1";
    public static final String NOTICE = "As condições e eventual custo da entrega são combinados diretamente com a loja. "
            + "O valor pago neste checkout corresponde aos produtos; a entrega é tratada separadamente.";

    private DeliveryPolicy() { }

    public static View current() { return new View(ID, VERSION, NOTICE, true); }

    public record View(String policyId, String version, String notice, boolean provisional) { }
}
