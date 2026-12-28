package com.insuretech.claims.experience;

import java.util.Map;

public record NotificationRequest(String claimId, Long historyId, String status, String email, String phone,
                                  Map<String, String> payload) {
}
