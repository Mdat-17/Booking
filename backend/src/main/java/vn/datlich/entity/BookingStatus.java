package vn.datlich.entity;

public enum BookingStatus {
    PENDING,
    CONFIRMED,
    REJECTED,
    CANCELLED,
    COMPLETED;

    public boolean canTransitionTo(BookingStatus target) {
        return switch (this) {
            case PENDING -> target == CONFIRMED || target == REJECTED || target == CANCELLED;
            case CONFIRMED -> target == COMPLETED || target == CANCELLED;
            case REJECTED, CANCELLED, COMPLETED -> false;
        };
    }
}
