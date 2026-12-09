package es.rpgbattlegauntlet.enums;

public enum ClaseHeroe {
    GUERRERO,
    MAGO,
    ARQUERO,
    SANADOR,
    PICARO,
    FORASTERO;

    public boolean esSecreta() {
        return this == FORASTERO;
    }
}
