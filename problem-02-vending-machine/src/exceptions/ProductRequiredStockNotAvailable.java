package exceptions;

public class ProductRequiredStockNotAvailable extends RuntimeException {
    public ProductRequiredStockNotAvailable(String message){
        super(message);
    }
}
