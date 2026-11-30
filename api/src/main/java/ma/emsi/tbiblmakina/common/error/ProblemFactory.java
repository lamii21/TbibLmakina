package ma.emsi.tbiblmakina.common.error;

import java.net.URI;
import java.time.Clock;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.web.RequestIdFilter;
import org.slf4j.MDC;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;

/**
 * Construit le format d'erreur uniforme de l'API : RFC 9457 (application/problem+json)
 * enrichi de {@code code} (clé stable), {@code timestamp} et {@code traceId}.
 */
@Component
@RequiredArgsConstructor
public class ProblemFactory {

    private static final String TYPE_PREFIX = "urn:tbiblmakina:problem:";

    private final Clock clock;

    public ProblemDetail create(HttpStatusCode status, String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        return enrich(problem, code);
    }

    public ProblemDetail create(HttpStatusCode status, String code, String detail, Map<String, Object> properties) {
        ProblemDetail problem = create(status, code, detail);
        properties.forEach(problem::setProperty);
        return problem;
    }

    /** Ajoute les champs communs à un ProblemDetail (y compris ceux produits par Spring MVC). */
    public ProblemDetail enrich(ProblemDetail problem, String code) {
        problem.setType(URI.create(TYPE_PREFIX + code.toLowerCase(Locale.ROOT).replace('_', '-')));
        problem.setProperty("code", code);
        problem.setProperty("timestamp", clock.instant());
        String traceId = MDC.get(RequestIdFilter.MDC_KEY);
        if (traceId != null) {
            problem.setProperty("traceId", traceId);
        }
        return problem;
    }
}
