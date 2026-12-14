package exceptions;

public class NoSpotAvailableException extends ParkingLotException {
    private static final long serialVersionUID = 1L;
    public NoSpotAvailableException(String message) { super(message); }
}
