package models;

import enums.Denomination;

import java.util.Map;

public record DispenseResult(Product product, int quantity,
                             Map<Denomination,Integer> change) {
}
