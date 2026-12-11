package ma.emsi.tbiblmakina.common.error;

/** Codes d'erreur stables renvoyés dans le champ {@code code} des réponses d'erreur. */
public final class ErrorCodes {

    // Génériques
    public static final String VALIDATION_FAILED = "VALIDATION_FAILED";
    public static final String MALFORMED_REQUEST = "MALFORMED_REQUEST";
    public static final String RESOURCE_NOT_FOUND = "RESOURCE_NOT_FOUND";
    public static final String INVALID_SORT_PROPERTY = "INVALID_SORT_PROPERTY";
    public static final String CONCURRENT_MODIFICATION = "CONCURRENT_MODIFICATION";
    public static final String DATA_INTEGRITY_VIOLATION = "DATA_INTEGRITY_VIOLATION";
    public static final String INTERNAL_ERROR = "INTERNAL_ERROR";

    // Sécurité
    public static final String AUTHENTICATION_REQUIRED = "AUTHENTICATION_REQUIRED";
    public static final String ACCESS_DENIED = "ACCESS_DENIED";
    public static final String INVALID_CREDENTIALS = "INVALID_CREDENTIALS";
    public static final String ACCOUNT_LOCKED = "ACCOUNT_LOCKED";
    public static final String ACCOUNT_DISABLED = "ACCOUNT_DISABLED";
    public static final String REFRESH_TOKEN_MISSING = "REFRESH_TOKEN_MISSING";
    public static final String REFRESH_TOKEN_INVALID = "REFRESH_TOKEN_INVALID";
    public static final String REFRESH_TOKEN_EXPIRED = "REFRESH_TOKEN_EXPIRED";
    public static final String REFRESH_TOKEN_REUSED = "REFRESH_TOKEN_REUSED";

    // Administration
    public static final String EMAIL_ALREADY_USED = "EMAIL_ALREADY_USED";
    public static final String CODE_ALREADY_USED = "CODE_ALREADY_USED";
    public static final String SELF_LOCKOUT = "SELF_LOCKOUT";
    public static final String LAST_ADMIN = "LAST_ADMIN";
    public static final String RESOURCE_IN_USE = "RESOURCE_IN_USE";
    public static final String INVALID_HIERARCHY = "INVALID_HIERARCHY";

    // Équipements, compteurs et fichiers (phase 2)
    public static final String METER_READING_DECREASING = "METER_READING_DECREASING";
    public static final String METER_READING_IN_FUTURE = "METER_READING_IN_FUTURE";
    public static final String FILE_TYPE_NOT_ALLOWED = "FILE_TYPE_NOT_ALLOWED";
    public static final String FILE_TOO_LARGE = "FILE_TOO_LARGE";
    public static final String CSV_INVALID = "CSV_INVALID";
    public static final String STORAGE_UNAVAILABLE = "STORAGE_UNAVAILABLE";

    // Connexion opérateur par PIN (phase 3, ADR 0008)
    public static final String TOO_MANY_ATTEMPTS = "TOO_MANY_ATTEMPTS";
    public static final String EMPLOYEE_NUMBER_ALREADY_USED = "EMPLOYEE_NUMBER_ALREADY_USED";
    public static final String PIN_TOO_WEAK = "PIN_TOO_WEAK";
    public static final String PIN_REQUIRES_OPERATOR = "PIN_REQUIRES_OPERATOR";
    public static final String PIN_REQUIRES_EMPLOYEE_NUMBER = "PIN_REQUIRES_EMPLOYEE_NUMBER";

    // Interventions : DI et OT (phase 3, ADR 0009)
    public static final String INVALID_WORK_REQUEST_STATUS = "INVALID_WORK_REQUEST_STATUS";
    public static final String WORK_REQUEST_ALREADY_CONVERTED = "WORK_REQUEST_ALREADY_CONVERTED";
    public static final String INVALID_TRANSITION = "INVALID_TRANSITION";
    public static final String TRANSITION_PRECONDITION_FAILED = "TRANSITION_PRECONDITION_FAILED";
    public static final String LOCKOUT_REQUIRED = "LOCKOUT_REQUIRED";
    public static final String LOCKOUT_INCOMPLETE = "LOCKOUT_INCOMPLETE";
    public static final String WORK_ORDER_NOT_EDITABLE = "WORK_ORDER_NOT_EDITABLE";
    public static final String INVALID_ASSIGNEE = "INVALID_ASSIGNEE";
    public static final String INVALID_FAILURE_CODE = "INVALID_FAILURE_CODE";
    public static final String LABOR_ALREADY_RUNNING = "LABOR_ALREADY_RUNNING";
    public static final String LABOR_NOT_RUNNING = "LABOR_NOT_RUNNING";
    public static final String INVALID_TIME_RANGE = "INVALID_TIME_RANGE";

    // Préventif, gammes et alertes (phase 4, ADR 0010 et 0011)
    public static final String PLAN_METER_INVALID = "PLAN_METER_INVALID";
    public static final String TASK_NOT_EDITABLE = "TASK_NOT_EDITABLE";
    public static final String INVALID_ALERT_STATUS = "INVALID_ALERT_STATUS";
    public static final String ALERT_ALREADY_HAS_WORK_REQUEST = "ALERT_ALREADY_HAS_WORK_REQUEST";

    // Stock (phase 5, ADR 0013)
    public static final String INSUFFICIENT_STOCK = "INSUFFICIENT_STOCK";
    public static final String RETURN_EXCEEDS_ISSUED = "RETURN_EXCEEDS_ISSUED";
    public static final String WORK_ORDER_NOT_OPEN = "WORK_ORDER_NOT_OPEN";
    public static final String INSUFFICIENT_RESERVATION = "INSUFFICIENT_RESERVATION";
    public static final String PURCHASE_REQUEST_ALREADY_OPEN = "PURCHASE_REQUEST_ALREADY_OPEN";
    public static final String INVALID_PURCHASE_REQUEST_TRANSITION = "INVALID_PURCHASE_REQUEST_TRANSITION";

    // Synchronisation hors ligne (phase 7, ADR 0015)
    public static final String SYNC_CURSOR_EXPIRED = "SYNC_CURSOR_EXPIRED";
    public static final String SYNC_CURSOR_INVALID = "SYNC_CURSOR_INVALID";
    public static final String CONFLICT_ALREADY_RESOLVED = "CONFLICT_ALREADY_RESOLVED";
    public static final String CONFLICT_NOT_RESOLVABLE = "CONFLICT_NOT_RESOLVABLE";

    private ErrorCodes() {
    }
}
