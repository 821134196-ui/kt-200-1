package com.port.yard.common.constant;

public interface YardConstants {

    int YARD_BAY_MAX_TIER = 5;
    int YARD_BAY_MAX_ROW = 6;

    String SLOT_SEPARATOR = "-";

    String FREE_STORAGE_DAYS_EMPTY = "7";
    String FREE_STORAGE_DAYS_LOADED = "5";

    int GATE_PASS_VALID_MINUTES = 120;

    int CONTAINER_NO_LENGTH = 11;
    String CONTAINER_NO_REGEX = "^[A-Z]{4}\\d{7}$";

    int SEAL_NO_MAX_LENGTH = 20;

    int EQUIPMENT_TASK_QUEUE_SIZE = 100;

    int STORAGE_FEE_CALCULATE_BATCH_SIZE = 500;
}
