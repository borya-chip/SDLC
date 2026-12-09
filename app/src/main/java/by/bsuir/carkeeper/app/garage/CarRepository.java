package by.bsuir.carkeeper.app.garage;

import java.util.List;
import java.util.Optional;

public interface CarRepository {

    Car saveCar(Car car);

    Optional<Car> findCar(long id);

    List<Car> findCarsByOwner(long ownerId);
}
