package ma.emsi.tbiblmakina.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import ma.emsi.tbiblmakina.common.error.ErrorCodes;
import ma.emsi.tbiblmakina.common.error.ProblemFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/**
 * Erreurs 401/403 levées par la chaîne de filtres Spring Security (avant les contrôleurs),
 * au même format JSON que {@link ma.emsi.tbiblmakina.common.error.GlobalExceptionHandler}.
 */
@Component
@RequiredArgsConstructor
public class ProblemResponseWriter {

    private final ProblemFactory problems;
    private final ObjectMapper objectMapper;

    public AuthenticationEntryPoint authenticationEntryPoint() {
        return (request, response, ex) -> write(response, problems.create(HttpStatus.UNAUTHORIZED,
                ErrorCodes.AUTHENTICATION_REQUIRED, "Authentication is required"));
    }

    public AccessDeniedHandler accessDeniedHandler() {
        return (request, response, ex) -> write(response, problems.create(
                HttpStatus.FORBIDDEN, ErrorCodes.ACCESS_DENIED, "You do not have permission to perform this action"));
    }

    private void write(HttpServletResponse response, ProblemDetail problem) throws IOException {
        response.setStatus(problem.getStatus());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getOutputStream(), problem);
    }
}
