package notificationServiceSpring.exception;

public class UnknownOperationException extends RuntimeException {

    public UnknownOperationException(String operation) {
        super("Неизвестная операция: '" + operation + "'. Ожидалось CREATED или DELETED");
    }
}
