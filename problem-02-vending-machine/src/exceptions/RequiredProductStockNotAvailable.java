package exceptions;

public class RequiredProductStockNotAvailable extends RuntimeException{
    public RequiredProductStockNotAvailable(String message) {
        super(message);
    }
}
