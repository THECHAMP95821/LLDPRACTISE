package exceptions;

public class TicketAlreadyClosedException extends ParkingLotException {
    public TicketAlreadyClosedException(String message) {
        super(message);
    }
}
