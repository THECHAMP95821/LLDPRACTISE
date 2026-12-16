package exceptions;

public class InvalidTicketException extends ParkingException {
    private static final long serialVersionUID = 1L;
    public InvalidTicketException(String message) { super(message); }
}
