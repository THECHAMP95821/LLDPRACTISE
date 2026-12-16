package exceptions;

public class NoSpotAvailableException extends ParkingLotException {
    public NoSpotAvailableException(String message) {
        super(message);
    }
}
