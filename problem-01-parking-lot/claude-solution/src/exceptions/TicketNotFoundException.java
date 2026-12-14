package exceptions;

public class TicketNotFoundException extends ParkingLotException {
    private static final long serialVersionUID = 1L;
    public TicketNotFoundException(String message) { super(message); }
}
