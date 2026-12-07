package ma.enset.virements;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VirementRepository extends JpaRepository<Virement, UUID> {}
