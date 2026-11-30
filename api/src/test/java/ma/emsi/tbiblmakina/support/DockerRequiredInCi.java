package ma.emsi.tbiblmakina.support;

import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.testcontainers.DockerClientFactory;

/**
 * Tests d'intégration :
 * <ul>
 *   <li>en local sans Docker : ignorés (poste de développement incomplet) ;</li>
 *   <li>en CI (variable {@code CI=true}, positionnée par GitHub Actions) : TOUJOURS exécutés.
 *       Si Docker manque, ils échouent au lieu d'être ignorés silencieusement.</li>
 * </ul>
 */
public class DockerRequiredInCi implements ExecutionCondition {

    static boolean isCi() {
        return "true".equalsIgnoreCase(System.getenv("CI"));
    }

    @Override
    public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
        if (isCi()) {
            return ConditionEvaluationResult.enabled("CI: integration tests are mandatory");
        }
        return DockerClientFactory.instance().isDockerAvailable()
                ? ConditionEvaluationResult.enabled("Docker available")
                : ConditionEvaluationResult.disabled("Docker not available locally: integration tests skipped");
    }
}
