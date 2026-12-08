package ma.emsi.tbiblmakina.meta;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Le fichier de contrat {@code docs/contracts/work-order-transitions.json}, lu par les tests du mobile
 * (ADR 0014), doit refléter exactement {@code WorkOrderStateMachine}. Après une modification de la machine
 * à états, régénérer le fichier puis le committer :
 *
 * <pre>./mvnw test -Dtest=WorkOrderTransitionsContractTest -Dcontract.update=true</pre>
 */
class WorkOrderTransitionsContractTest {

    static final Path CONTRACT = Path.of("..", "docs", "contracts", "work-order-transitions.json");

    static String render() throws IOException {
        ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
        return mapper.writeValueAsString(WorkOrderTransitionsContract.current()).replace("\r\n", "\n") + "\n";
    }

    @Test
    void theVersionedContractFileMatchesTheStateMachine() throws IOException {
        String expected = render();
        if (Boolean.getBoolean("contract.update")) {
            Files.writeString(CONTRACT, expected, StandardCharsets.UTF_8);
        }
        assertThat(Files.exists(CONTRACT))
                .as("%s is missing: run ./mvnw test -Dtest=WorkOrderTransitionsContractTest -Dcontract.update=true",
                        CONTRACT.toAbsolutePath().normalize())
                .isTrue();
        String actual = Files.readString(CONTRACT, StandardCharsets.UTF_8).replace("\r\n", "\n");
        assertThat(actual)
                .as("The state machine changed: run ./mvnw test -Dtest=WorkOrderTransitionsContractTest "
                        + "-Dcontract.update=true and commit docs/contracts/work-order-transitions.json")
                .isEqualTo(expected);
    }

    @Test
    void theTechnicianExecutionTransitionsAreTheOnesTheMobileCopies() {
        // ADR 0014 : la copie mobile se limite aux transitions du droit EXECUTE.
        assertThat(WorkOrderTransitionsContract.current().transitions().stream()
                .filter(t -> t.right() == ma.emsi.tbiblmakina.intervention.order.WorkOrderStateMachine.Right.EXECUTE)
                .map(t -> t.from() + ">" + t.to()))
                .containsExactlyInAnyOrder("PLANNED>IN_PROGRESS", "IN_PROGRESS>WAITING_PARTS",
                        "WAITING_PARTS>IN_PROGRESS", "IN_PROGRESS>DONE");
    }
}
