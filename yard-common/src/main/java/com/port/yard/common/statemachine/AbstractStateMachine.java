package com.port.yard.common.statemachine;

import com.port.yard.common.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
public abstract class AbstractStateMachine<S extends Enum<S>, E extends Enum<E>> implements StateMachine<S, E> {

    private final Map<S, Map<E, TransitionConfig<S, E>>> transitions = new ConcurrentHashMap<>();
    protected volatile S currentState;

    protected AbstractStateMachine(S initialState) {
        this.currentState = initialState;
        initTransitions();
    }

    protected abstract void initTransitions();

    protected void addTransition(S source, S target, E event) {
        addTransition(source, target, event, null, null);
    }

    protected void addTransition(S source, S target, E event, Runnable action) {
        addTransition(source, target, event, null, action);
    }

    protected void addTransition(S source, S target, E event, java.util.function.Supplier<Boolean> guard, Runnable action) {
        transitions.computeIfAbsent(source, k -> new ConcurrentHashMap<>())
                .put(event, new TransitionConfig<>(target, guard, action));
    }

    @Override
    public S getCurrentState() {
        return currentState;
    }

    @Override
    public boolean canTransition(S targetState) {
        return transitions.getOrDefault(currentState, Collections.emptyMap())
                .values().stream()
                .anyMatch(c -> c.target.equals(targetState) && (c.guard == null || c.guard.get()));
    }

    @Override
    public S transition(E event) {
        Map<E, TransitionConfig<S, E>> eventMap = transitions.get(currentState);
        if (eventMap == null || !eventMap.containsKey(event)) {
            throw new BusinessException(409,
                    String.format("状态不合法: 当前状态[%s]不允许事件[%s]", currentState, event));
        }
        TransitionConfig<S, E> config = eventMap.get(event);
        if (config.guard != null && !config.guard.get()) {
            throw new BusinessException(409, "状态流转前置条件不满足");
        }
        S oldState = currentState;
        currentState = config.target;
        log.info("状态流转: {} --[{}]--> {}", oldState, event, currentState);
        if (config.action != null) {
            try {
                config.action.run();
            } catch (Exception e) {
                log.error("状态流转动作执行失败", e);
                throw new BusinessException("状态流转动作执行失败: " + e.getMessage());
            }
        }
        onStateChanged(oldState, currentState, event);
        return currentState;
    }

    protected void onStateChanged(S oldState, S newState, E event) {
    }

    @Override
    public List<S> getAvailableStates() {
        return transitions.getOrDefault(currentState, Collections.emptyMap())
                .values().stream()
                .filter(c -> c.guard == null || c.guard.get())
                .map(c -> c.target)
                .distinct()
                .collect(Collectors.toList());
    }

    protected static class TransitionConfig<S, E> {
        final S target;
        final java.util.function.Supplier<Boolean> guard;
        final Runnable action;

        TransitionConfig(S target, java.util.function.Supplier<Boolean> guard, Runnable action) {
            this.target = target;
            this.guard = guard;
            this.action = action;
        }
    }
}
