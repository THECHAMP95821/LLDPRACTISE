package strategies;

import models.Spot;

import java.util.Optional;
import java.util.SortedSet;

public class NearestFirstSpotAllocationStrategy implements ISpotAllocationStrategy{
    @Override
    public Optional<Spot> chooseSpot(SortedSet<Spot> available) {
        return available.isEmpty() ? Optional.empty() : Optional.of(available.first());
    }
}
