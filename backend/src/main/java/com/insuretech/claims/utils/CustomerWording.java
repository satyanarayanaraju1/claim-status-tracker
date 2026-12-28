package com.insuretech.claims.utils;

import com.insuretech.claims.enums.ClaimStatus;

/** Plain-language text for the customer tracker. */
public record CustomerWording(String headline, String nextStep) {
    public static CustomerWording of(ClaimStatus status) {
        return switch (status) {
            case LODGED -> new CustomerWording("We have received your claim",
                    "An adjuster will pick it up and start reviewing it.");
            case UNDER_ASSESSMENT -> new CustomerWording("We are reviewing your claim",
                    "There is nothing you need to do right now.");
            case AWAITING_DOCUMENTS -> new CustomerWording("We need something from you",
                    "Please send us the items listed below so we can continue.");
            case APPROVED -> new CustomerWording("Your claim is approved",
                    "We are arranging your settlement or repair.");
            case REPAIR_IN_PROGRESS -> new CustomerWording("Your repair is under way",
                    "Our repair partner is carrying out the work.");
            case SETTLED -> new CustomerWording("Your claim is settled",
                    "Payment has been made. This claim is now closed.");
            case REJECTED -> new CustomerWording("Your claim was not accepted",
                    "The reason is shown below. Contact us if you have questions.");
        };
    }
}
