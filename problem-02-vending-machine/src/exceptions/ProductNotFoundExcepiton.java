package exceptions;

public class ProductNotFoundExcepiton extends RuntimeException{
    public ProductNotFoundExcepiton(String message){
        super(message);
    }
}
