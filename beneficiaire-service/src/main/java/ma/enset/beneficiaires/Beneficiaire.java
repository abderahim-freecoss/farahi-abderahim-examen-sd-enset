package ma.enset.beneficiaires;

import jakarta.persistence.*;
import java.util.UUID;

import ma.enset.bank.BankEvents.*;

@Entity
public class Beneficiaire {
    @Id
    public UUID id;
    public String nom;
    public String prenom;
    public String rib;
    @Enumerated(EnumType.STRING)
    public TypePersonne type;

    protected Beneficiaire() {}

    Beneficiaire(BeneficiaireCree event) {
        id = event.id();
        nom = event.nom();
        prenom = event.prenom();
        rib = event.rib();
        type = event.type();
    }
}
