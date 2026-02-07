package com.fintech.backend.service;

import com.fintech.backend.annotation.Audited;
import com.fintech.backend.model.*;
import com.fintech.backend.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

@Service
public class PortfolioService {

    @Autowired
    private PortfolioRepository portfolioRepository;

    @Autowired
    private HoldingRepository holdingRepository;

    @Autowired
    private UserRepository userRepository; // Accessing existing User model

    @Autowired
    private StockDataService stockDataService;

    public Portfolio getPortfolio(Long userId) {
        return portfolioRepository.findByUserId(userId)
                .orElseGet(() -> createEmptyPortfolio(userId));
    }

    private Portfolio createEmptyPortfolio(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Portfolio portfolio = new Portfolio();
        portfolio.setUser(user);
        return portfolioRepository.save(portfolio);
    }

    @Transactional
    @Audited
    public Holding buyStock(Long userId, String symbol, int quantity, InvestmentType investmentType) {
        String upperSymbol = symbol.toUpperCase();
        Stock stock = stockDataService.refreshStock(upperSymbol); // Get latest price
        Portfolio portfolio = getPortfolio(userId);

        // In a real app, check user balance here

        Optional<Holding> existingHolding = portfolio.getHoldings().stream()
                .filter(h -> h.getStockSymbol().equalsIgnoreCase(upperSymbol)
                        && h.getInvestmentType() == investmentType)
                .findFirst();

        Holding holding;
        if (existingHolding.isPresent()) {
            holding = existingHolding.get();
            // Recalculate average price
            BigDecimal totalValue = holding.getAverageBuyPrice().multiply(new BigDecimal(holding.getQuantity()))
                    .add(stock.getCurrentPrice().multiply(new BigDecimal(quantity)));
            int newQuantity = holding.getQuantity() + quantity;
            holding.setAverageBuyPrice(
                    totalValue.divide(new BigDecimal(newQuantity), 4, java.math.RoundingMode.HALF_UP));
            holding.setQuantity(newQuantity);
        } else {
            holding = new Holding();
            holding.setPortfolio(portfolio);
            holding.setStockSymbol(upperSymbol);
            holding.setQuantity(quantity);
            holding.setAverageBuyPrice(stock.getCurrentPrice());
            holding.setInvestmentType(investmentType);
            holding.setPurchaseDate(java.time.LocalDateTime.now());
            portfolio.getHoldings().add(holding);
        }

        return holdingRepository.save(holding);
    }

    @Transactional
    @Audited
    public Holding sellStock(Long userId, String symbol, int quantity, InvestmentType investmentType) {
        String upperSymbol = symbol.toUpperCase();
        Portfolio portfolio = getPortfolio(userId);

        Holding holding = portfolio.getHoldings().stream()
                .filter(h -> h.getStockSymbol().equalsIgnoreCase(upperSymbol)
                        && h.getInvestmentType() == investmentType)
                .findFirst()
                .orElseThrow(() -> new RuntimeException(
                        "Holding not found for symbol: " + upperSymbol + " (" + investmentType + ")"));

        if (holding.getQuantity() < quantity) {
            throw new RuntimeException("Not enough shares to sell");
        }

        holding.setQuantity(holding.getQuantity() - quantity);

        if (holding.getQuantity() == 0) {
            portfolio.getHoldings().remove(holding);
            holdingRepository.delete(holding);
            return null;
        }

        return holdingRepository.save(holding);
    }
}
