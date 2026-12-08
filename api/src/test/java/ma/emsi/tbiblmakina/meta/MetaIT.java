package ma.emsi.tbiblmakina.meta;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.file.Files;
import ma.emsi.tbiblmakina.security.RoleCode;
import ma.emsi.tbiblmakina.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;

/** {@code GET /api/meta/work-order-transitions} : réservé aux utilisateurs connectés, identique au contrat. */
class MetaIT extends AbstractIntegrationTest {

    @Test
    void anyAuthenticatedUserReadsTheSameTableAsTheVersionedContract() throws Exception {
        mvc.perform(get("/api/meta/work-order-transitions")).andExpect(status().isUnauthorized());

        JsonNode served = json(mvc.perform(get("/api/meta/work-order-transitions")
                        .header("Authorization", bearer(createUser(RoleCode.TECHNICIAN))))
                .andExpect(status().isOk()).andReturn());
        JsonNode file = objectMapper.readTree(Files.readString(WorkOrderTransitionsContractTest.CONTRACT));
        assertThat(served).isEqualTo(file);
        assertThat(served.get("transitions").size()).isEqualTo(9);
    }
}
