package com.port.yard.yard.algorithm;

import lombok.Data;

import java.util.List;

@Data
public class SlotAllocation {

    private String containerNo;

    private String slotCode;

    private String zoneType;

    private int score;

    private List<String> reasons;

    private List<Alternative> alternatives;

    @Data
    public static class Alternative {
        private String slotCode;
        private int score;

        public Alternative(String slotCode, int score) {
            this.slotCode = slotCode;
            this.score = score;
        }
    }
}
