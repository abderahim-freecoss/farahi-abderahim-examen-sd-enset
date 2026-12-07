package ma.enset.beneficiaires;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BeneficiaireRepository extends JpaRepository<Beneficiaire, UUID> {}
