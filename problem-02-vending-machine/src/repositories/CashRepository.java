package repositories;

import enums.Denomination;

import java.util.EnumMap;
import java.util.Map;

public class CashRepository {
    private Map<Denomination, Integer>cash = new EnumMap<>(Denomination.class);

    public CashRepository(Map<Denomination, Integer> cash) {
        this.cash = cash;
    }
}
