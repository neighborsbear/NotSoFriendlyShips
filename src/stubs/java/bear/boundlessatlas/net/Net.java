package bear.boundlessatlas.net;

import bear.boundlessatlas.survey.Pin;

public final class Net {
    public record EditPin(Pin pin, boolean remove) {
    }
}
