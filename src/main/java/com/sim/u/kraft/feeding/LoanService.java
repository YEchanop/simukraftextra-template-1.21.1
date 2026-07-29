package com.sim.u.kraft.feeding;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class LoanService {
    public static final int REPAYMENT_DAYS = 30;
    public static final double OVERDUE_INTEREST_RATE = 0.02;

    private static final Map<UUID, LoanData> cityLoans = new ConcurrentHashMap<>();

    public static class LoanData {
        private final UUID cityId;
        private final double principal;
        private final long loanGameDay;
        private boolean repaid;

        public LoanData(UUID cityId, double principal, long loanGameDay) {
            this.cityId = cityId;
            this.principal = principal;
            this.loanGameDay = loanGameDay;
            this.repaid = false;
        }

        public UUID cityId() {
            return cityId;
        }

        public double principal() {
            return principal;
        }

        public long loanGameDay() {
            return loanGameDay;
        }

        public boolean isRepaid() {
            return repaid;
        }

        public void setRepaid(boolean repaid) {
            this.repaid = repaid;
        }
    }

    public static LoanData getCityLoan(UUID cityId) {
        return cityLoans.get(cityId);
    }

    public static boolean hasActiveLoan(UUID cityId) {
        LoanData loan = cityLoans.get(cityId);
        return loan != null && !loan.isRepaid();
    }

    public static class LoanResult {
        private final boolean success;
        private final String message;

        public LoanResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public boolean success() {
            return success;
        }

        public String message() {
            return message;
        }
    }

    public static LoanResult requestLoan(ServerPlayer player, double amount) {
        if (amount <= 0) {
            return new LoanResult(false, "贷款金额必须大于0");
        }

        ServerLevel level = player.serverLevel();
        UUID playerId = player.getUUID();

        var cityOpt = SimuKraftCompat.findPlayerCity(level, playerId);
        if (cityOpt.isEmpty()) {
            return new LoanResult(false, "您未加入任何城市");
        }

        UUID cityId = cityOpt.get().cityId();

        if (!SimuKraftCompat.hasMemberPermission(level, cityId, playerId)) {
            return new LoanResult(false, "您没有权限申请贷款");
        }

        if (hasActiveLoan(cityId)) {
            return new LoanResult(false, "您的城市已有未还清的贷款");
        }

        long currentGameDay = getCurrentGameDay(level);

        boolean depositSuccess = SimuKraftCompat.depositCityFunds(level, cityId, player, amount, "申请贷款");
        if (!depositSuccess) {
            return new LoanResult(false, "贷款发放失败");
        }

        cityLoans.put(cityId, new LoanData(cityId, amount, currentGameDay));

        return new LoanResult(true, null);
    }

    public static LoanResult repayLoan(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        UUID playerId = player.getUUID();

        var cityOpt = SimuKraftCompat.findPlayerCity(level, playerId);
        if (cityOpt.isEmpty()) {
            return new LoanResult(false, "您未加入任何城市");
        }

        UUID cityId = cityOpt.get().cityId();

        if (!SimuKraftCompat.hasMemberPermission(level, cityId, playerId)) {
            return new LoanResult(false, "您没有权限还款");
        }

        LoanData loan = cityLoans.get(cityId);
        if (loan == null || loan.isRepaid()) {
            return new LoanResult(false, "您的城市没有未还清的贷款");
        }

        double totalAmount = calculateTotalRepayment(level, loan);
        double currentBalance = SimuKraftCompat.getCityBalance(level, cityId);

        if (currentBalance < totalAmount) {
            return new LoanResult(false, "城市资金不足，需要 " + String.format("%.2f", totalAmount));
        }

        boolean withdrawSuccess = SimuKraftCompat.withdrawCityFunds(level, cityId, player, totalAmount, "偿还贷款");
        if (!withdrawSuccess) {
            return new LoanResult(false, "扣款失败");
        }

        loan.setRepaid(true);

        return new LoanResult(true, String.format("%.2f", totalAmount));
    }

    public static double calculateTotalRepayment(ServerLevel level, LoanData loan) {
        long currentDay = getCurrentGameDay(level);
        long overdueDays = Math.max(0, currentDay - loan.loanGameDay() - REPAYMENT_DAYS);
        
        double total = loan.principal();
        for (int i = 0; i < overdueDays; i++) {
            total *= (1 + OVERDUE_INTEREST_RATE);
        }
        
        return total;
    }

    public static long getCurrentGameDay(ServerLevel level) {
        return level.getGameTime() / 24000;
    }

    public static long getRemainingDays(ServerLevel level, LoanData loan) {
        long currentDay = getCurrentGameDay(level);
        return REPAYMENT_DAYS - (currentDay - loan.loanGameDay());
    }

    public static double calculateInterest(ServerLevel level, LoanData loan) {
        long currentDay = getCurrentGameDay(level);
        long overdueDays = Math.max(0, currentDay - loan.loanGameDay() - REPAYMENT_DAYS);
        
        if (overdueDays == 0) {
            return 0;
        }
        
        double interest = loan.principal();
        for (int i = 0; i < overdueDays; i++) {
            interest *= (1 + OVERDUE_INTEREST_RATE);
        }
        
        return interest - loan.principal();
    }
}