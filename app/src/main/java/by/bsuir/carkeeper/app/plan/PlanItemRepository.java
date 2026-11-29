package by.bsuir.carkeeper.app.plan;

import java.util.List;
import java.util.Optional;

public interface PlanItemRepository {

    PlanItem savePlanItem(PlanItem item);

    Optional<PlanItem> findPlanItem(long id);

    List<PlanItem> findPlanItems(long carId);
}
