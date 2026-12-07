package ma.enset.beneficiaires;

import java.util.UUID;
import ma.enset.bank.BankEvents.*;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;

class BeneficiaireAggregateTest {
    private final AggregateTestFixture<BeneficiaireAggregate> fixture = new AggregateTestFixture<>(BeneficiaireAggregate.class);
    private final UUID id = UUID.randomUUID();

    @Test
    void accepteUnRibValide() {
        String rib = "000000000000000000000098";
        fixture.givenNoPriorActivity()
                .when(new BeneficiaireAggregate.Creer(id, "Amine", "Nora", rib, TypePersonne.PHYSIQUE))
                .expectEvents(new BeneficiaireCree(id, "Amine", "Nora", rib, TypePersonne.PHYSIQUE));
    }

    @Test
    void refuseUnRibInvalide() {
        fixture.givenNoPriorActivity()
                .when(new BeneficiaireAggregate.Creer(id, "Amine", "Nora", "123", TypePersonne.PHYSIQUE))
                .expectException(IllegalArgumentException.class)
                .expectExceptionMessage("RIB invalide");
    }
}
