package xyz.catuns.spring.base.constraint.parser;

public class ConstraintViolationInfo {
    private final String type;  // UNIQUE, FOREIGN_KEY, NOT_NULL, CHECK
    private final String constraintName;
    private final String field;
    private final String value;
    private final String userFriendlyMessage;

    public ConstraintViolationInfo(String type, String constraintName, String field, String value,
                                   String userFriendlyMessage) {
        this.type = type;
        this.constraintName = constraintName;
        this.field = field;
        this.value = value;
        this.userFriendlyMessage = userFriendlyMessage;
    }

    public String getType() {
        return type;
    }

    public String getConstraintName() {
        return constraintName;
    }

    public String getField() {
        return field;
    }

    public String getValue() {
        return value;
    }

    public String getUserFriendlyMessage() {
        return userFriendlyMessage;
    }
}
