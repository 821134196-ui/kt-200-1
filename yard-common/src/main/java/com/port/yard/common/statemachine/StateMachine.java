package com.port.yard.common.statemachine;

import java.util.List;

public interface StateMachine<S, E> {

    S getCurrentState();

    boolean canTransition(S targetState);

    S transition(E event);

    List<S> getAvailableStates();

    interface StateTransition<S, E> {
        S source();
        S target();
        E event();
        default boolean guard() { return true; }
        default void action() {}
    }
}
