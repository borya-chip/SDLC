package by.bsuir.carkeeper.app.journal;

import java.util.List;
import java.util.Optional;

public interface ServiceRecordRepository {

    ServiceRecord saveRecord(ServiceRecord record);

    Optional<ServiceRecord> findRecord(long id);

    List<ServiceRecord> findRecords(long carId);
}
