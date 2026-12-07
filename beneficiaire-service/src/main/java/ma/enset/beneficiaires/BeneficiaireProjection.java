package ma.enset.beneficiaires;

import ma.enset.bank.BankEvents.*;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

@Component
@ProcessingGroup("beneficiaires")
public class BeneficiaireProjection {
    private final BeneficiaireRepository repository;

    public BeneficiaireProjection(BeneficiaireRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    public void on(BeneficiaireCree event) {
        if (!repository.existsById(event.id())) {
            repository.save(new Beneficiaire(event));
        }
    }

}
