package by.bsuir.carkeeper.app.garage;

/** Поля формы «Добавить автомобиль»; {@code annualMileage = null} – по умолчанию 15 000 км. */
public record CarForm(String make, String model, int year, EngineType engine, String vin, String plate,
                      int currentMileage, Integer annualMileage) {
}
