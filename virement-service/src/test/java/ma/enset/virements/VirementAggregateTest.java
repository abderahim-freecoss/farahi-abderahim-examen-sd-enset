package ma.enset.virements;

import java.util.UUID;
import ma.enset.bank.BankEvents.*;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Instant;

class VirementAggregateTest {
    private final AggregateTestFixture<VirementAggregate> fixture = new AggregateTestFixture<>(VirementAggregate.class);
    private final UUID id = UUID.randomUUID();

    private final UUID beneficiaire = UUID.randomUUID();
    private final String rib = "000000000000000000000010";
    private final Instant date = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void creeUnVirement() {
        fixture.givenNoPriorActivity().when(creer("150")).expectEvents(evenement());
    }

    @Test
    void refuseCentDirhams() {
        fixture.givenNoPriorActivity().when(creer("100"))
                .expectExceptionMessage("Le montant doit être supérieur à 100 DH");
    }

    @Test
    void refuseUnSoldeInsuffisant() {
        fixture.givenNoPriorActivity().when(creer("251")).expectExceptionMessage("Solde insuffisant");
    }

    @Test
    void executeDepuisPending() {
        fixture.given(evenement()).when(new VirementAggregate.ChangerEtat(id, EtatVirement.EXECUTED))
                .expectEvents(new EtatVirementModifie(id, EtatVirement.EXECUTED));
    }

    @Test
    void refuseDepuisUnEtatTerminal() {
        fixture.given(evenement(), new EtatVirementModifie(id, EtatVirement.CANCELED))
                .when(new VirementAggregate.ChangerEtat(id, EtatVirement.EXECUTED))
                .expectExceptionMessage("Transition d’état interdite");
    }

    private VirementAggregate.Creer creer(String montant) {
        return new VirementAggregate.Creer(id, beneficiaire, rib, new BigDecimal(montant),
                "Test", date, TypeVirement.NORMAL);
    }

    private VirementCree evenement() {
        return new VirementCree(id, beneficiaire, rib, new BigDecimal("150"), "Test", date, TypeVirement.NORMAL);
    }
}
