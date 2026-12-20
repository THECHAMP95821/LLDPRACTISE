package states;

import exceptions.InvalidArgumentException;
import exceptions.ProductNotAvailableException;
import exceptions.RequiredProductStockNotAvailable;
import models.SelectedProduct;
import models.SlotView;

import java.util.concurrent.locks.ReentrantLock;

public class IdleState implements IState{

    static final IdleState INSTANCE = new IdleState();

    private IdleState(){}

    @Override
    public void selectProduct(VendingMachineContext ctx, long productId, int quantity) {
        ReentrantLock ctxLock = ctx.lock();
        ctxLock.lock();
        try{
            if(quantity<=0){
                throw new InvalidArgumentException("QUANTITY CANT BE NON-POSITIVE");
            }
            SlotView slot = ctx.inventory().findByID(productId).orElseThrow(
                    ()->new ProductNotAvailableException("PRODUCT ID %s NOT AVAILABLE".formatted(productId))
            );
            if(slot.quantity()<quantity){
                throw new RequiredProductStockNotAvailable("RequiredProductStockNotAvailable");
            }
            ctx.setSelectedProduct(new SelectedProduct(slot.product(), quantity));
            ctx.setCurrentState(InsertMoneyState.INSTANCE);
        }
        finally {
            ctxLock.unlock();
        }
    }
}
