package ma.enset.beneficiaires;

import java.math.BigInteger;
import java.util.UUID;
import ma.enset.bank.BankEvents.*;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class BeneficiaireAggregate {
    @AggregateIdentifier
    private UUID id;

    protected BeneficiaireAggregate() {}

    public record Creer(@TargetAggregateIdentifier UUID id, String nom, String prenom, String rib, TypePersonne type) {}

    @CommandHandler
    public BeneficiaireAggregate(Creer commande) {
        if (!ribValide(commande.rib())) {
            throw new IllegalArgumentException("RIB invalide");
        }
        apply(new BeneficiaireCree(commande.id(), commande.nom(), commande.prenom(), commande.rib(), commande.type()));
    }

    @EventSourcingHandler
    public void on(BeneficiaireCree evenement) {
        id = evenement.id();
    }

    private boolean ribValide(String rib) {
        return rib != null && rib.matches("[0-9]{24}")
                && new BigInteger(rib).mod(BigInteger.valueOf(97)).equals(BigInteger.ONE);
    }
}
