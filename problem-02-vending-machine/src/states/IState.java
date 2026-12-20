package states;

import enums.Denomination;
import exceptions.IllegalStateException;
import models.Product;

import java.util.Map;

public interface IState {
    default void selectProduct(VendingMachineContext ctx, long productId, int quantity){
        throw new IllegalStateException("INVALID STATE");
    }

    default void insertMoney(Map<Denomination,Integer> money){
        throw new IllegalStateException("INVALID STATE");
    }

    default void cancel(){
        throw new IllegalStateException("INVALID STATE");
    }

}
