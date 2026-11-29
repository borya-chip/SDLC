package by.bsuir.carkeeper.app.garage;

import java.util.List;

public interface MileageRepository {

    MileageReading saveReading(MileageReading reading);

    /** Показания автомобиля по возрастанию даты. */
    List<MileageReading> findReadings(long carId);
}
