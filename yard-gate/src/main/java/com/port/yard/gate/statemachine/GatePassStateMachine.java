package com.port.yard.gate.statemachine;

import com.port.yard.common.enums.GatePassStatusEnum;
import com.port.yard.common.statemachine.AbstractStateMachine;
import lombok.Getter;

@Getter
public class GatePassStateMachine extends AbstractStateMachine<GatePassStatusEnum, GatePassEventEnum> {

    private final String passNo;

    public GatePassStateMachine(String passNo, GatePassStatusEnum initialState) {
        super(initialState == null ? GatePassStatusEnum.PENDING : initialState);
        this.passNo = passNo;
    }

    @Override
    protected void initTransitions() {
        addTransition(GatePassStatusEnum.PENDING, GatePassStatusEnum.OCR_VERIFY, GatePassEventEnum.START_OCR);
        addTransition(GatePassStatusEnum.PENDING, GatePassStatusEnum.CANCELED, GatePassEventEnum.CANCEL);

        addTransition(GatePassStatusEnum.OCR_VERIFY, GatePassStatusEnum.WEIGHING, GatePassEventEnum.OCR_PASSED);
        addTransition(GatePassStatusEnum.OCR_VERIFY, GatePassStatusEnum.INSPECTING, GatePassEventEnum.OCR_PASSED_INSPECT);
        addTransition(GatePassStatusEnum.OCR_VERIFY, GatePassStatusEnum.REJECTED, GatePassEventEnum.OCR_FAILED);
        addTransition(GatePassStatusEnum.OCR_VERIFY, GatePassStatusEnum.CANCELED, GatePassEventEnum.CANCEL);

        addTransition(GatePassStatusEnum.WEIGHING, GatePassStatusEnum.INSPECTING, GatePassEventEnum.WEIGH_DONE_INSPECT);
        addTransition(GatePassStatusEnum.WEIGHING, GatePassStatusEnum.APPROVED, GatePassEventEnum.WEIGH_DONE);
        addTransition(GatePassStatusEnum.WEIGHING, GatePassStatusEnum.REJECTED, GatePassEventEnum.WEIGH_OVERLOAD);
        addTransition(GatePassStatusEnum.WEIGHING, GatePassStatusEnum.CANCELED, GatePassEventEnum.CANCEL);

        addTransition(GatePassStatusEnum.INSPECTING, GatePassStatusEnum.APPROVED, GatePassEventEnum.INSPECT_PASSED);
        addTransition(GatePassStatusEnum.INSPECTING, GatePassStatusEnum.REJECTED, GatePassEventEnum.INSPECT_FAILED);
        addTransition(GatePassStatusEnum.INSPECTING, GatePassStatusEnum.CANCELED, GatePassEventEnum.CANCEL);

        addTransition(GatePassStatusEnum.APPROVED, GatePassStatusEnum.COMPLETED, GatePassEventEnum.PASS_COMPLETE);
    }

    public static GatePassStateMachine restore(String passNo, GatePassStatusEnum currentState) {
        return new GatePassStateMachine(passNo, currentState);
    }
}
