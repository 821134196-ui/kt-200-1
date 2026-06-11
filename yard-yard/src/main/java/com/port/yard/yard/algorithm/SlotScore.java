package com.port.yard.yard.algorithm;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class SlotScore {

    private String slotCode;

    private int score;

    private int baseScore;

    private int zoneTypeBonus;

    private int containerTypeBonus;

    private int weightDistribution;

    private int shipVoyageBonus;

    private int lowestTierBonus;

    private List<String> reasons = new ArrayList<>();

    public int total() {
        return baseScore + zoneTypeBonus + containerTypeBonus + weightDistribution
                + shipVoyageBonus + lowestTierBonus;
    }
}
