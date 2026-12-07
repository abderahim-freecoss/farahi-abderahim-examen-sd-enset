package ma.enset.virements;

import ma.enset.bank.BankEvents.*;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

@Component
@ProcessingGroup("virements")
public class VirementProjection {
    private final VirementRepository repository;
    private final BeneficiaireReferences references;

    public VirementProjection(VirementRepository repository, BeneficiaireReferences references) {
        this.repository = repository;
        this.references = references;
    }

    @EventHandler
    public void on(VirementCree event) {
        if (!repository.existsById(event.id())) {
            repository.save(new Virement(event));
        }
    }

    @EventHandler
    public void on(BeneficiaireCree event) {
        references.save(new BeneficiaireReference(event.id()));
    }

    @EventHandler
    public void on(EtatVirementModifie event) {
        Virement virement = repository.findById(event.id()).orElseThrow();
        virement.etat = event.etat();
        repository.save(virement);
    }
}
