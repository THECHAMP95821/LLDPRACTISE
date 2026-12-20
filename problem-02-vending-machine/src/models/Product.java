package models;

import exceptions.InvalidArgumentException;

public record Product(long productId, String name, long price) {
    public Product{
        if(price<=0) throw new InvalidArgumentException("Price cant be non-positive");
    }
}
