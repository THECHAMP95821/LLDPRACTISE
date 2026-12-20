package models;

public class SelectedProduct {
    private Product product;
    private Integer quantity;

    public void setProduct(Product product) {
        this.product = product;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public SelectedProduct(Product product, Integer quantity) {
        this.product = product;
        this.quantity = quantity;
    }
}
