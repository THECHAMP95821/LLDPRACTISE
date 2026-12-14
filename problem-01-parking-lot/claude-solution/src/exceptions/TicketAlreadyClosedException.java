package exceptions;

public class TicketAlreadyClosedException extends ParkingLotException {
    private static final long serialVersionUID = 1L;
    public TicketAlreadyClosedException(String message) { super(message); }
}
