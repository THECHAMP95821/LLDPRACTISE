package exceptions;

public class DuplicateVehicleException extends ParkingException {
    private static final long serialVersionUID = 1L;
    public DuplicateVehicleException(String message) { super(message); }
}
