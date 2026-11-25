package citylogic.event;

import citylogic.domain.CityGrid;
import citylogic.domain.CityState;

import java.util.ArrayList;
import java.util.List;

/**
 * Random event that provides a bailout loan.
 * It has a 25% probability of being drawn, but it triggers ONLY
 * if the player's budget has dropped below zero.
 */
public class BankLoanEvent implements RandomEvent {

    @Override
    public String getName() {
        return "Bank Loan";
    }

    @Override
    public double getProbability() {
        // 25% probability at each tick
        return 0.25;
    }

    @Override
    public List<String> apply(CityState state, CityGrid grid) {
        List<String> messages = new ArrayList<>();

        // Check if the player's budget is actually negative
        if (state.getBudget() < 0) {
            // Calculate how much is needed to reach 0
            double deficit = Math.abs(state.getBudget());
            
            // Gives you the money to cover the deficit + $2000 extra to restart
            double loanAmount = deficit + 2000.0;
            
            state.updateBudget(loanAmount);
            
            messages.add("BANK BAILOUT: You were bankrupt! The bank granted you an emergency fund of $" + String.format("%.1f", loanAmount) + ".");
        }

        // If the budget was not negative, the message list remains empty and nothing happens
        return messages;
    }
}