package uk.org.grant.getkanban;

import org.junit.Test;

import static org.hamcrest.core.Is.is;
import static org.junit.Assert.assertThat;

public class FinancialCharacterizationTest {
    @Test
    public void billingDay() {
        assertThat(FinancialSummary.getBillingDay(9), is(9));
        assertThat(FinancialSummary.getBillingDay(10), is(12));
        assertThat(FinancialSummary.getBillingDay(12), is(12));
        assertThat(FinancialSummary.getBillingDay(13), is(15));
    }

    @Test
    public void revenueMultiplier() {
        assertThat(FinancialSummary.getRevenueMultiplier(9), is(10));
        assertThat(FinancialSummary.getRevenueMultiplier(12), is(15));
        assertThat(FinancialSummary.getRevenueMultiplier(21), is(30));
    }

    @Test
    public void initialBoardSummary() {
        FinancialSummary s = new FinancialSummary(new Board());
        assertThat(s.getNewSubscribers(9), is(20));
        assertThat(s.getNewSubscribers(12), is(0));
        assertThat(s.getTotalSubscribersToDate(9), is(20));
        assertThat(s.getTotalSubscribersToDate(18), is(20));
        assertThat(s.getBillingCycleRevenue(9), is(200));
        assertThat(s.getBillingCycleRevenue(12), is(300));
        assertThat(s.getFinesOrPayments(15), is(-1500));
        assertThat(s.getFinesOrPayments(9), is(0));
        assertThat(s.getBillingCycleGrossProfit(15), is(-1100));
        assertThat(s.getTotalGrossProfitToDate(9), is(200));
        assertThat(s.getTotalGrossProfitToDate(21), is(500));
        assertThat(s.compareTo(new FinancialSummary(new Board())), is(0));
    }

    @Test
    public void summaryText() {
        String[] lines = new FinancialSummary(new Board()).toString().split("\n");
        assertThat(lines.length, is(7));
        assertThat(lines[1].startsWith("New Subscribers"), is(true));
        assertThat(lines[6].startsWith("Gross Profit To Date"), is(true));
    }

    @Test
    public void padLeft() {
        FinancialSummary s = new FinancialSummary(new Board());
        assertThat(s.padLeft("ab"), is("      ab"));
        assertThat(s.padLeft(42), is("      42"));
    }

    @Test
    public void statisticsPercentiles() {
        FinancialSummaryStatistics stats = new FinancialSummaryStatistics();
        stats.add(new FinancialSummary(new Board()));
        stats.add(new FinancialSummary(new Board()));
        assertThat(stats.percentile(50).getTotalGrossProfitToDate(21), is(500));
    }

    @Test(expected = IndexOutOfBoundsException.class)
    public void statisticsPercentileZeroOutOfBounds() {
        FinancialSummaryStatistics stats = new FinancialSummaryStatistics();
        stats.add(new FinancialSummary(new Board()));
        stats.percentile(0);
    }

    @Test
    public void fixedProfile() {
        assertThat(new FixedSubscriberProfile().getSubscribers(5), is(0));
        assertThat(new FixedSubscriberProfile(7).getSubscribers(99), is(7));
    }

    @Test
    public void variableProfile() {
        int[] v = new int[15];
        for (int i = 0; i < 15; i++) {
            v[i] = i * 2;
        }
        VariableSubscriberProfile p = new VariableSubscriberProfile(v);
        assertThat(p.getSubscribers(1), is(0));
        assertThat(p.getSubscribers(15), is(28));
        assertThat(p.getSubscribers(40), is(28));
    }

    @Test(expected = IllegalArgumentException.class)
    public void variableProfileZeroCycleTime() {
        new VariableSubscriberProfile(new int[15]).getSubscribers(0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void variableProfileWrongLength() {
        new VariableSubscriberProfile(new int[3]);
    }

    @Test
    public void wipLimitAdjustment() {
        WipLimitAdjustment w = new WipLimitAdjustment(11, 1, 2, 3, 4, 5);
        assertThat(w.getDay(), is(11));
        assertThat(w.getExpedite(), is(1));
        assertThat(w.getSelected(), is(2));
        assertThat(w.getAnalysis(), is(3));
        assertThat(w.getDevelopment(), is(4));
        assertThat(w.getTest(), is(5));
        assertThat(w.toString(), is("[EXP=1; SEL=2; ANA=3; DEV=4; TST=5]"));
    }

    @Test
    public void classOfServiceValues() {
        assertThat(ClassOfService.valueOf("EXPEDITE"), is(ClassOfService.EXPEDITE));
        assertThat(ClassOfService.values().length, is(2));
    }

    @Test
    public void dayFactoryOrdinalsAndContext() {
        DaysFactory f = new DaysFactory(false);
        assertThat(f.getDay(10).getOrdinal(), is(10));
        assertThat(f.getDay(17).toString(), is("D17"));
        assertThat(f.getDay(5).getOrdinal(), is(5));
        Board b = new Board();
        Day d = new Day(3);
        Context c = new Context(b, d);
        assertThat(c.getBoard() == b, is(true));
        assertThat(c.getDay() == d, is(true));
        DayStore.setDay(d);
        assertThat(DayStore.getDay() == d, is(true));
    }

    @Test
    public void boardInitialDice() {
        Board b = new Board();
        assertThat(b.getDice().size(), is(7));
        assertThat(b.getDice(State.ANALYSIS).size(), is(2));
        assertThat(b.getDice(State.DEVELOPMENT).size(), is(3));
        assertThat(b.getDice(State.TEST).size(), is(2));
        assertThat(b.toString().startsWith("\nBacklog\n-------\n"), is(true));
    }

    @Test
    public void boardClearRemovesEverything() {
        Board b = new Board();
        b.clear();
        assertThat(b.getCards().size(), is(0));
        assertThat(b.getDice().size(), is(0));
    }

    @Test
    public void boardRejectsFourthAdjustment() {
        Board b = new Board();
        b.putAdjustment(new WipLimitAdjustment(11, 0, 2, 2, 4, 3));
        b.putAdjustment(new WipLimitAdjustment(12, 0, 2, 2, 4, 3));
        b.putAdjustment(new WipLimitAdjustment(13, 0, 2, 2, 4, 3));
        try {
            b.putAdjustment(new WipLimitAdjustment(14, 0, 2, 2, 4, 3));
            throw new AssertionError("expected IllegalStateException");
        } catch (IllegalStateException e) {
            assertThat(e.getMessage(), is("Too many WIP adjustments"));
        }
    }
}
