package repositories;

import enums.Denominations;

import java.util.EnumMap;
import java.util.Map;

public class CashRepository {
    private Map<Denominations, Integer> cashBox = new EnumMap<>(Denominations.class);

}
