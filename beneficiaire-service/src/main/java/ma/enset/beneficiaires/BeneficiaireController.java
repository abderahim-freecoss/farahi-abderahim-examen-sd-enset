package ma.enset.beneficiaires;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import ma.enset.bank.BankEvents.*;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/beneficiaires")
public class BeneficiaireController {
    private final CommandGateway commands;
    private final BeneficiaireRepository repository;

    public BeneficiaireController(CommandGateway commands, BeneficiaireRepository repository) {
        this.commands = commands;
        this.repository = repository;
    }

    @GetMapping
    public List<Beneficiaire> lister() {
        return repository.findAll(Sort.by("id"));
    }

    @GetMapping("/{id}")
    public Beneficiaire lire(@PathVariable UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PostMapping
    public ResponseEntity<Map<String, UUID>> creer(@Valid @RequestBody Demande demande) {
        UUID id = UUID.randomUUID();
        envoyer(new BeneficiaireAggregate.Creer(id, demande.nom().trim(), demande.prenom().trim(), demande.rib().trim(), demande.type()));
        return ResponseEntity.accepted().location(URI.create("/api/beneficiaires/" + id)).body(Map.of("id", id));
    }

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

    public record Demande(@NotBlank @Size(max = 100) String nom, @NotBlank @Size(max = 100) String prenom,
                       @NotBlank String rib, @NotNull TypePersonne type) {}
}
