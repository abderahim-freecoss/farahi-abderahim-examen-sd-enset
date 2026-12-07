package ma.enset.virements;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

@Entity
public class BeneficiaireReference {
    @Id
    private UUID id;

    protected BeneficiaireReference() {}

    BeneficiaireReference(UUID id) {
        this.id = id;
    }
}

interface BeneficiaireReferences extends JpaRepository<BeneficiaireReference, UUID> {}
