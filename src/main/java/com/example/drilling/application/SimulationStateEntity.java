package com.example.drilling.application;

import akka.Done;
import akka.javasdk.annotations.Component;
import akka.javasdk.keyvalueentity.KeyValueEntity;
import com.example.drilling.domain.SimulationSnapshot;

@Component(id = "simulation-state")
public class SimulationStateEntity extends KeyValueEntity<SimulationSnapshot> {

    @Override
    public SimulationSnapshot emptyState() {
        return SimulationSnapshot.empty();
    }

    public Effect<Done> updateSnapshot(SimulationSnapshot snapshot) {
        return effects().updateState(snapshot).thenReply(Done.getInstance());
    }

    public ReadOnlyEffect<SimulationSnapshot> getSnapshot() {
        return effects().reply(currentState());
    }
}
