package com.example.drilling.agents;

import com.example.drilling.domain.ScenarioPhase;

@FunctionalInterface
public interface AgentMock<I, O> {
    O process(I input, ScenarioPhase currentPhase);
}
