package uk.org.grant.getkanban.card;

import org.junit.Test;
import uk.org.grant.getkanban.Board;
import uk.org.grant.getkanban.Context;
import uk.org.grant.getkanban.Day;
import uk.org.grant.getkanban.State;

import java.math.BigDecimal;

import static org.hamcrest.core.Is.is;
import static org.junit.Assert.assertThat;

public class CardCharacterizationTest {
    private static Context ctx(int day) {
        return new Context(new Board(), new Day(day));
    }

    @Test
    public void sizeValues() {
        assertThat(Card.Size.VERY_HIGH.getValue(), is(new BigDecimal(40)));
        assertThat(Card.Size.HIGH.getValue(), is(new BigDecimal(20)));
        assertThat(Card.Size.MEDIUM.getValue(), is(new BigDecimal(10)));
        assertThat(Card.Size.LOW.getValue(), is(new BigDecimal(5)));
        assertThat(Card.Size.NONE.getValue(), is(new BigDecimal(1)));
    }

    @Test(expected = IllegalArgumentException.class)
    public void unknownCardThrows() {
        Cards.getCard("nope");
    }

    @Test
    public void blockerStartsWithSevenAndReduces() {
        Blocker b = new Blocker();
        assertThat(b.getRemainingWork(), is(7));
        b.doWork(3);
        assertThat(b.getRemainingWork(), is(4));
        b.doWork(10);
        assertThat(b.getRemainingWork(), is(-6));
    }

    @Test
    public void blockerIsStoredOnCard() {
        Card c = Cards.getCard("S11");
        Blocker b = new Blocker();
        c.setBlocker(b);
        assertThat(c.getBlocker() == b, is(true));
    }

    @Test
    public void standardCardWork() {
        Card c = Cards.getCard("S11");
        assertThat(c.getRemainingWork(), is(16));
        c.doWork(State.ANALYSIS, 3);
        assertThat(c.getRemainingWork(State.ANALYSIS), is(0));
        assertThat(c.getRemainingWork(), is(13));
        assertThat(c.getSize(), is(Card.Size.MEDIUM));
        assertThat(c.getDueDate(), is(-1));
        assertThat(c.getFineOrPayment(), is(0));
    }

    @Test
    public void preDeployedStandardCard() {
        Card c = Cards.getCard("S1");
        assertThat(c.getDaySelected(), is(1));
        assertThat(c.getDayDeployed(), is(9));
        assertThat(c.getCycleTime(), is(8));
        assertThat(c.getSubscribers(), is(5));
    }

    @Test
    public void undeployedStandardCardHasNoSubscribers() {
        assertThat(Cards.getCard("S11").getSubscribers(), is(0));
    }

    @Test
    public void selectAndDeployStandardCard() {
        Card c = Cards.getCard("S11");
        c.onSelected(ctx(10));
        assertThat(c.getDaySelected(), is(10));
        c.onReadyToDeploy(ctx(12));
        c.onDeployed(ctx(13));
        assertThat(c.getDayDeployed(), is(13));
        assertThat(c.getCycleTime(), is(3));
        assertThat(c.getSubscribers(), is(11));
    }

    @Test(expected = IllegalStateException.class)
    public void cannotDeployUnselectedStandardCard() {
        Cards.getCard("S11").onDeployed(ctx(10));
    }

    @Test(expected = IllegalStateException.class)
    public void cannotDeployBeforeSelectionDay() {
        Card c = Cards.getCard("S11");
        c.onSelected(ctx(12));
        c.onDeployed(ctx(11));
    }

    @Test
    public void standardCardEqualityByName() {
        assertThat(Cards.getCard("S11").equals(Cards.getCard("S11")), is(true));
        assertThat(Cards.getCard("S11").equals(Cards.getCard("S12")), is(false));
        assertThat(Cards.getCard("S11").equals("S11"), is(false));
        assertThat(Cards.getCard("S11").hashCode(), is("S11".hashCode()));
    }

    @Test
    public void fixedDateCardBeforeDeployment() {
        Card f1 = Cards.getCard("F1");
        assertThat(f1.getDueDate(), is(15));
        assertThat(f1.getSubscribers(), is(0));
        assertThat(f1.getFineOrPayment(), is(-1500));
        assertThat(f1.toString(), is("F1[4/3/6]"));
    }

    @Test
    public void fixedDateCardDeployedOnTime() {
        Card f2 = Cards.getCard("F2");
        f2.onDeployed(ctx(20));
        assertThat(f2.getDayDeployed(), is(20));
        assertThat(f2.getSubscribers(), is(30));
        assertThat(f2.getFineOrPayment(), is(0));
    }

    @Test
    public void fixedDateCardDeployedLate() {
        Card f1 = Cards.getCard("F1");
        f1.onDeployed(ctx(16));
        assertThat(f1.getSubscribers(), is(0));
        assertThat(f1.getFineOrPayment(), is(-1500));
    }

    @Test
    public void fixedDateCardExpeditableAndEquality() {
        Card f1 = Cards.getCard("F1");
        assertThat(f1.isExpeditable(new Day(12)), is(false));
        assertThat(f1.isExpeditable(new Day(13)), is(true));
        assertThat(f1.equals(Cards.getCard("F1")), is(true));
        assertThat(f1.equals(Cards.getCard("F2")), is(false));
        assertThat(f1.equals(Cards.getCard("S11")), is(false));
        assertThat(f1.hashCode(), is("F1".hashCode()));
    }

    @Test
    public void expediteCardAlwaysExpeditable() {
        Card e1 = Cards.getCard("E1");
        assertThat(e1.isExpeditable(new Day(1)), is(true));
        assertThat(e1.getDueDate(), is(18));
        assertThat(e1.getSize(), is(Card.Size.NONE));
        assertThat(e1.getFineOrPayment(), is(0));
        e1.onDeployed(ctx(17));
        assertThat(e1.getFineOrPayment(), is(4000));
    }

    @Test
    public void intangibleCardBasics() {
        Card i1 = Cards.getCard("I1");
        assertThat(i1.getSubscribers(), is(0));
        assertThat(i1.getCostOfDelay(new Day(1)), is(800));
        assertThat(Cards.getCard("I2").getCostOfDelay(new Day(1)), is(800));
        assertThat(Cards.getCard("I3").getCostOfDelay(new Day(1)), is(700));
        assertThat(i1.getRemainingWork(), is(7));
    }

    @Test
    public void i3DeploymentAddsFiveCardsToBacklog() {
        Context c = ctx(12);
        int before = c.getBoard().getOptions().getCards().size();
        Card i3 = Cards.getCard("I3");
        i3.onSelected(c);
        i3.onDeployed(c);
        assertThat(c.getBoard().getOptions().getCards().size(), is(before + 5));
    }
}
