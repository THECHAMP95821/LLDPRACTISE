package states;

import enums.Denomination;
import exceptions.IllegalStateException;
import models.Product;

import java.util.Map;

public interface IState {
    default void selectProduct(VendingMachineContext ctx, long productId, int quantity){
        throw new IllegalStateException("INVALID STATE");
    }

    default void insertMoney(VendingMachineContext ctx,Map<Denomination,Integer> money){
        throw new IllegalStateException("INVALID STATE");
    }

    default void cancel(VendingMachineContext ctx){
        throw new IllegalStateException("INVALID STATE");
    }

    default void dispense(VendingMachineContext ctx){
        throw new IllegalStateException("INVALID STATE");
    }

}
