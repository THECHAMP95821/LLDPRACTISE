package strategies;

import models.Spot;

import java.util.Optional;
import java.util.SortedSet;

public interface ISpotAllocationStrategy {
    public Optional<Spot> chooseSpot(SortedSet<Spot> available);
}
