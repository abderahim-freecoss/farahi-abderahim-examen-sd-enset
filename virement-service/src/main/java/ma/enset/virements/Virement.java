package ma.enset.virements;

import jakarta.persistence.*;
import java.util.UUID;
import java.math.BigDecimal;
import java.time.Instant;
import ma.enset.bank.BankEvents.*;

@Entity
public class Virement {
    @Id
    public UUID id;
    public UUID beneficiaireId;
    public String ribCompteDebite;
    @Column(precision = 19, scale = 2)
    public BigDecimal montant;
    public String description;
    public Instant date;
    @Enumerated(EnumType.STRING)
    public TypeVirement type;
    @Enumerated(EnumType.STRING)
    public EtatVirement etat;

    protected Virement() {}

    Virement(VirementCree event) {
        id = event.id();
        beneficiaireId = event.beneficiaireId();
        ribCompteDebite = event.ribCompteDebite();
        montant = event.montant();
        description = event.description();
        date = event.date();
        type = event.type();
        etat = EtatVirement.PENDING;
    }
}
