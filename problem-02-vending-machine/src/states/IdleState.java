package states;

import exceptions.IllegalStateException;
import exceptions.ProductNotFoundExcepiton;
import exceptions.ProductRequiredStockNotAvailable;
import models.Product;
import models.SelectedProduct;
import repositories.InventoryRepository;

public class IdleState implements IVendingMachineState{

    @Override
    public void selectProduct(VendingMachineContext ctx, int productId, int quantity) {
        if(quantity<=0) throw new IllegalStateException("QUANTITY CANT BE NEGATIVE");
        InventoryRepository inventory = ctx.inventoryRepository();
        Product product=inventory.findById(productId)
                .orElseThrow(()->new ProductNotFoundExcepiton("PRODUCT ID %s DOESNT EXIST".formatted(productId)));
        int qty=inventory.getQuantitiy(productId).orElse(0);
        if(qty<quantity) throw new ProductRequiredStockNotAvailable("PRODUCT ID %s DOESNT EXIST".formatted(productId));
        ctx.setSelectedProduct(new SelectedProduct(product, quantity));
        ctx.setState(new InsertMoneyState());
    }
}
