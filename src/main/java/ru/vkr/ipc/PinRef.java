package ru.vkr.ipc;

import java.util.Objects;

public class PinRef {
    public String componentRef;
    public String pin;

    public PinRef() {
    }

    public PinRef(String componentRef, String pin) {
        this.componentRef = componentRef;
        this.pin = pin;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PinRef other)) {
            return false;
        }
        return Objects.equals(componentRef, other.componentRef) && Objects.equals(pin, other.pin);
    }

    @Override
    public int hashCode() {
        return Objects.hash(componentRef, pin);
    }
}
