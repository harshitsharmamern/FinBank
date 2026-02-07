package com.fintech.backend.controller;

import com.fintech.backend.model.User;
import com.fintech.backend.repository.UserRepository;
import com.fintech.backend.service.PortfolioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/portfolio")
@CrossOrigin(origins = "http://localhost:3000", allowCredentials = "true")
public class PortfolioController {

    @Autowired
    private PortfolioService portfolioService;

    @Autowired
    private UserRepository userRepository;

    private User getAuthenticatedUser(Authentication auth, String accountId) {
        String accountNumber = null;
        if (auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser")) {
            accountNumber = auth.getName();
        } else if (accountId != null) {
            accountNumber = accountId;
        }

        if (accountNumber == null) {
            throw new RuntimeException("Unauthorized: User not logged in and no account ID provided");
        }

        final String finalAccountNumber = accountNumber;
        return userRepository.findByAccountNumber(finalAccountNumber)
                .orElseThrow(() -> new RuntimeException("User not found: " + finalAccountNumber));
    }

    @GetMapping
    public ResponseEntity<?> getPortfolio(@RequestParam(required = false) String accountId, Authentication auth) {
        try {
            User user = getAuthenticatedUser(auth, accountId);
            return ResponseEntity.ok(portfolioService.getPortfolio(user.getId()));
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/buy")
    public ResponseEntity<?> buyStock(@RequestBody Map<String, Object> payload, Authentication auth) {
        try {
            String accountId = payload.containsKey("accountId") ? payload.get("accountId").toString() : null;
            User user = getAuthenticatedUser(auth, accountId);

            // Validate UPI PIN if using accountId fallback
            if (auth == null || !auth.isAuthenticated() || auth.getPrincipal().equals("anonymousUser")) {
                String upiPin = payload.containsKey("upiPin") ? payload.get("upiPin").toString() : null;
                if (upiPin == null || !upiPin.equals(user.getUpiPin())) {
                    throw new RuntimeException("Invalid or missing UPI PIN");
                }
            }

            String symbol = (String) payload.get("symbol");
            int quantity = (int) payload.get("quantity");
            String typeStr = (String) payload.getOrDefault("investmentType", "SHORT_TERM");
            com.fintech.backend.model.InvestmentType type = com.fintech.backend.model.InvestmentType.valueOf(typeStr);

            return ResponseEntity.ok(portfolioService.buyStock(user.getId(), symbol, quantity, type));
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/sell")
    public ResponseEntity<?> sellStock(@RequestBody Map<String, Object> payload, Authentication auth) {
        try {
            String accountId = payload.containsKey("accountId") ? payload.get("accountId").toString() : null;
            User user = getAuthenticatedUser(auth, accountId);

            // Validate UPI PIN if using accountId fallback
            if (auth == null || !auth.isAuthenticated() || auth.getPrincipal().equals("anonymousUser")) {
                String upiPin = payload.containsKey("upiPin") ? payload.get("upiPin").toString() : null;
                if (upiPin == null || !upiPin.equals(user.getUpiPin())) {
                    throw new RuntimeException("Invalid or missing UPI PIN");
                }
            }

            String symbol = (String) payload.get("symbol");
            int quantity = (int) payload.get("quantity");
            String typeStr = (String) payload.getOrDefault("investmentType", "SHORT_TERM");
            com.fintech.backend.model.InvestmentType type = com.fintech.backend.model.InvestmentType.valueOf(typeStr);

            portfolioService.sellStock(user.getId(), symbol, quantity, type);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.status(401).body(Map.of("error", e.getMessage()));
        }
    }
}
