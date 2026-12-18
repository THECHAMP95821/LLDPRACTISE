package states;

import exceptions.IllegalStateException;
import models.Product;

public interface IVendingMachineState {

    default void selectProduct(VendingMachineContext ctx, int productId, int quantity){
        throw new IllegalStateException("Invalid State");
    }


}
