package by.bsuir.carkeeper.app.plan;

import by.bsuir.carkeeper.app.garage.EngineType;

import java.util.List;

public interface RegulationRepository {

    void saveRegulation(EngineType engine, List<RegulationItem> items);

    /** Пустой список, если регламент для типа двигателя не задан. */
    List<RegulationItem> findRegulation(EngineType engine);
}
