package by.bsuir.carkeeper.core;

/** Статус позиции плана ТО (REQ-FUNC-008); порядок констант – порядок вывода на панели. */
public enum MaintenanceStatus {
    OVERDUE("Просрочено"),
    SOON("Скоро"),
    OK("В норме");

    private final String label;

    MaintenanceStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
