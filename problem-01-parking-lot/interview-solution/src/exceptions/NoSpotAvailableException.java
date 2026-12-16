package exceptions;

public class NoSpotAvailableException extends ParkingException {
    private static final long serialVersionUID = 1L;
    public NoSpotAvailableException(String message) { super(message); }
}
