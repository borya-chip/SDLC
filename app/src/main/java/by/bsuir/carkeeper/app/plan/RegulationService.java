package by.bsuir.carkeeper.app.plan;

import by.bsuir.carkeeper.app.access.Role;
import by.bsuir.carkeeper.app.access.UserAccount;
import by.bsuir.carkeeper.app.common.NotFoundException;
import by.bsuir.carkeeper.app.garage.EngineType;

import java.util.List;

/** UC-20 «Вести справочник регламентов» – только администратор (REQ-FUNC-002, 005). */
public class RegulationService {

    private final RegulationRepository regulations;

    public RegulationService(RegulationRepository regulations) {
        this.regulations = regulations;
    }

    public void save(UserAccount actor, EngineType engine, List<RegulationItem> items) {
        if (actor.role() != Role.ADMIN) {
            // раздел «Администрирование» для пользователя не существует
            throw new NotFoundException("раздел администрирования");
        }
        regulations.saveRegulation(engine, List.copyOf(items));
    }

    public List<RegulationItem> regulation(EngineType engine) {
        return regulations.findRegulation(engine);
    }
}
