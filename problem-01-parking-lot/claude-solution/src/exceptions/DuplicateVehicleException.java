package exceptions;

public class DuplicateVehicleException extends ParkingLotException {
    public DuplicateVehicleException(String message) {
        super(message);
    }
}
