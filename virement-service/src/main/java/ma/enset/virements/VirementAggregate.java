package ma.enset.virements;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import ma.enset.bank.BankEvents.*;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class VirementAggregate {
    @AggregateIdentifier
    private UUID id;
    private EtatVirement etat;

    protected VirementAggregate() {}

    public record Creer(@TargetAggregateIdentifier UUID id, UUID beneficiaireId, String ribCompteDebite,
                        BigDecimal montant, String description, Instant date, TypeVirement type) {}
    public record ChangerEtat(@TargetAggregateIdentifier UUID id, EtatVirement etat) {}

    @CommandHandler
    public VirementAggregate(Creer commande) {
        if (commande.montant().compareTo(new BigDecimal("100")) <= 0) {
            throw new IllegalArgumentException("Le montant doit être supérieur à 100 DH");
        }
        if (commande.montant().compareTo(soldeSimule(commande.ribCompteDebite())) > 0) {
            throw new IllegalArgumentException("Solde insuffisant");
        }
        apply(new VirementCree(commande.id(), commande.beneficiaireId(), commande.ribCompteDebite(),
                commande.montant(), commande.description(), commande.date(), commande.type()));
    }

    @CommandHandler
    public void traiter(ChangerEtat commande) {
        if (etat != EtatVirement.PENDING || commande.etat() == null || commande.etat() == EtatVirement.PENDING) {
            throw new IllegalStateException("Transition d’état interdite");
        }
        apply(new EtatVirementModifie(id, commande.etat()));
    }

    @EventSourcingHandler
    public void on(VirementCree evenement) {
        id = evenement.id();
        etat = EtatVirement.PENDING;
    }

    @EventSourcingHandler
    public void on(EtatVirementModifie evenement) {
        etat = evenement.etat();
    }

    private BigDecimal soldeSimule(String rib) {
        return rib.endsWith("0") ? new BigDecimal("250") : new BigDecimal("5000");
    }
}
