
package com.mamun.ayna.payments;

/**
 * Supported AYNA payout methods.
 * Actual money transfers require a secure backend.
 */
public enum PaymentMethod {

    BKASH("bkash", "bKash", true),
    NAGAD("nagad", "Nagad", true),
    ROCKET("rocket", "Rocket", true),
    UPAY("upay", "upay", true),
    BANK_TRANSFER("bank", "Bank Transfer", false);

    private final String code;
    private final String displayName;
    private final boolean mobileFinancialService;

    PaymentMethod(
            String code,
            String displayName,
            boolean mobileFinancialService
    ) {
        this.code = code;
        this.displayName = displayName;
        this.mobileFinancialService = mobileFinancialService;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isMobileFinancialService() {
        return mobileFinancialService;
    }

    public static PaymentMethod fromCode(String code) {
        if (code == null) {
            return null;
        }

        String normalized = code.trim();

        for (PaymentMethod method : values()) {
            if (method.code.equalsIgnoreCase(normalized)
                    || method.name().equalsIgnoreCase(normalized)) {
                return method;
            }
        }

        return null;
    }
}
