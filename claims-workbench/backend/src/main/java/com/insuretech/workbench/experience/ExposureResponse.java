package com.insuretech.workbench.experience;

import java.math.BigDecimal;

public record ExposureResponse(String market, String currency, long openClaims, BigDecimal reserved,
                               BigDecimal paid, BigDecimal outstanding) {
}
