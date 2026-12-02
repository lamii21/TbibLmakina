package ma.emsi.tbiblmakina.user.dto;

final class UserValidation {

    /** Au moins une lettre et un chiffre (la longueur est contrôlée par @Size). */
    static final String PASSWORD_PATTERN = "^(?=.*[A-Za-z])(?=.*\\d).+$";
    static final String PASSWORD_MESSAGE = "must contain at least one letter and one digit";
    static final String PHONE_PATTERN = "^[+0-9 ().-]*$";
    static final String LANGUAGE_PATTERN = "^(fr|ar|en)$";
    /** Matricule : lettres, chiffres, tiret, point, souligné (vide = aucun matricule). */
    static final String EMPLOYEE_NUMBER_PATTERN = "^[A-Za-z0-9._-]*$";

    private UserValidation() {
    }
}
