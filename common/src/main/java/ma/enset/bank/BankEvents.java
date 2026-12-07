package ma.enset.bank;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class BankEvents {
    private BankEvents() {}

    public enum TypePersonne { PHYSIQUE, MORALE }
    public enum TypeVirement { NORMAL, INSTANTANE }
    public enum EtatVirement { PENDING, EXECUTED, REJECTED, CANCELED }

    public record BeneficiaireCree(UUID id, String nom, String prenom, String rib, TypePersonne type) {}
    public record VirementCree(UUID id, UUID beneficiaireId, String ribCompteDebite, BigDecimal montant,
                              String description, Instant date, TypeVirement type) {}
    public record EtatVirementModifie(UUID id, EtatVirement etat) {}
}
