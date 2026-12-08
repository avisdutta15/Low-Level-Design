package com.lld.paymentgateway.entities;

public class Merchant {
    private final String merchantId;
    private final String name;
    private final String apiKey;         // simplified auth
    private final String webhookUrl;     // where to send status callbacks

    public Merchant(String merchantId, String name, String apiKey, String webhookUrl) {
        this.merchantId = merchantId;
        this.name = name;
        this.apiKey = apiKey;
        this.webhookUrl = webhookUrl;
    }

    public String getMerchantId() { return merchantId; }
    public String getName() { return name; }
    public String getApiKey() { return apiKey; }
    public String getWebhookUrl() { return webhookUrl; }
}