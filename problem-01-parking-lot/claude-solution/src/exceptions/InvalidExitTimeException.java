package exceptions;

public class InvalidExitTimeException extends ParkingLotException {
    private static final long serialVersionUID = 1L;
    public InvalidExitTimeException(String message) { super(message); }
}
