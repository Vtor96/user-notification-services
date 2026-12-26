package notificationServiceSpring.model;

import notificationServiceSpring.exception.UnknownOperationException;

public enum OperationType {
    CREATED,
    DELETED;

    public static OperationType from(String value) {
        if (value != null) {
            try {
                return valueOf(value.trim());
            } catch (IllegalArgumentException ignored) {
                // упадём в UnknownOperationException ниже
            }
        }
        throw new UnknownOperationException(value);
    }
}
