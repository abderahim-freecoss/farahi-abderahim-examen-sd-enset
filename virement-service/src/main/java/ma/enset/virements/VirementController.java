package ma.enset.virements;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.math.BigDecimal;
import java.time.Instant;
import ma.enset.bank.BankEvents.*;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/virements")
public class VirementController {
    private final CommandGateway commands;
    private final VirementRepository repository;
    private final BeneficiaireReferences references;

    public VirementController(CommandGateway commands, VirementRepository repository, BeneficiaireReferences references) {
        this.commands = commands;
        this.repository = repository;
        this.references = references;
    }

    @GetMapping
    public List<Virement> lister() {
        return repository.findAll(Sort.by("id"));
    }

    @GetMapping("/{id}")
    public Virement lire(@PathVariable UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PostMapping
    public ResponseEntity<Map<String, UUID>> creer(@Valid @RequestBody Demande demande) {
        if (!references.existsById(demande.beneficiaireId())) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Bénéficiaire introuvable dans la projection");
        }
        UUID id = UUID.randomUUID();
        envoyer(new VirementAggregate.Creer(id, demande.beneficiaireId(), demande.ribCompteDebite(),
                demande.montant(), demande.description().trim(), Instant.now(), demande.type()));
        return ResponseEntity.accepted().location(URI.create("/api/virements/" + id)).body(Map.of("id", id));
    }

    @PatchMapping("/{id}/etat")
    public ResponseEntity<Void> changerEtat(@PathVariable UUID id, @Valid @RequestBody Changement demande) {
        lire(id);
        envoyer(new VirementAggregate.ChangerEtat(id, demande.etat()));
        return ResponseEntity.accepted().build();
    }

    public record Changement(@NotNull EtatVirement etat) {}

    private void envoyer(Object commande) {
        try {
            commands.sendAndWait(commande);
        } catch (RuntimeException e) {
            String message = e.getMessage();
            if (message != null && (message.contains("RIB invalide") || message.contains("100 DH")
                    || message.contains("Solde insuffisant") || message.contains("Transition d’état interdite"))) {
                throw new ResponseStatusException(message.contains("Transition d’état interdite")
                        ? HttpStatus.CONFLICT : HttpStatus.UNPROCESSABLE_ENTITY, message);
            }
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service de commandes indisponible");
        }
    }

    public record Demande(@NotNull UUID beneficiaireId, @NotBlank @Pattern(regexp = "[0-9]{24}") String ribCompteDebite,
                       @NotNull @Digits(integer = 17, fraction = 2) BigDecimal montant,
                       @NotBlank @Size(max = 255) String description, @NotNull TypeVirement type) {}
}
