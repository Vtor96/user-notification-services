package notificationServiceSpring.event;

public record UserEvent(String operation, String email) {

    public static final String CREATED = "CREATED";
    public static final String DELETED = "DELETED";

    public static UserEvent created(String email) {
        return new UserEvent(CREATED, email);
    }

    public static UserEvent deleted(String email) {
        return new UserEvent(DELETED, email);
    }
}
